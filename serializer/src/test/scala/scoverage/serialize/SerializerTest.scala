package scoverage.serialize

import java.io.File
import java.io.StringWriter
import java.nio.file.Files

import munit.FunSuite
import scoverage.domain.ClassType
import scoverage.domain.Constants
import scoverage.domain.Coverage
import scoverage.domain.Location
import scoverage.domain.Statement

class SerializerTest extends FunSuite {
  private val sourceRoot = new File(".").getCanonicalFile()

  test("coverage should be serializable into plain text") {
    val coverage = Coverage()
    coverage.add(
      Statement(
        Location(
          "org.scoverage",
          "test",
          "org.scoverage.test",
          ClassType.Trait,
          "mymethod",
          new File(sourceRoot, "mypath").getAbsolutePath()
        ),
        14,
        100,
        200,
        4,
        "def test : String",
        "test",
        "DefDef",
        true,
        1
      )
    )
    val expected =
      s"""# Coverage data, format version: ${Constants.CoverageDataFormatVersion}
         |# Statement data:
         |# - id
         |# - source path
         |# - package name
         |# - class name
         |# - class type (Class, Object or Trait)
         |# - full class name
         |# - method name
         |# - start offset
         |# - end offset
         |# - line number
         |# - symbol name
         |# - tree name
         |# - is branch
         |# - invocations count
         |# - is ignored
         |# - description (can be multi-line)
         |# '\f' sign
         |# ------------------------------------------
         |14
         |mypath
         |org.scoverage
         |test
         |Trait
         |org.scoverage.test
         |mymethod
         |100
         |200
         |4
         |test
         |DefDef
         |true
         |1
         |false
         |def test : String
         |\f
         |""".stripMargin
    val writer = new StringWriter()
    val actual = Serializer.serialize(coverage, writer, sourceRoot)
    assertEquals(expected, writer.toString)
  }

  test("coverage should be eserializable from plain text") {
    val input =
      s"""# Coverage data, format version: ${Constants.CoverageDataFormatVersion}
         |# Statement data:
         |# - id
         |# - source path
         |# - package name
         |# - class name
         |# - class type (Class, Object or Trait)
         |# - full class name
         |# - method name
         |# - start offset
         |# - end offset
         |# - line number
         |# - symbol name
         |# - tree name
         |# - is branch
         |# - invocations count
         |# - is ignored
         |# - description (can be multi-line)
         |# '\f' sign
         |# ------------------------------------------
         |14
         |mypath
         |org.scoverage
         |test
         |Trait
         |org.scoverage.test
         |mymethod
         |100
         |200
         |4
         |test
         |DefDef
         |true
         |1
         |false
         |def test : String
         |\f
         |""".stripMargin
        .split(System.lineSeparator())
        .iterator
    val statements = List(
      Statement(
        Location(
          "org.scoverage",
          "test",
          "org.scoverage.test",
          ClassType.Trait,
          "mymethod",
          new File(sourceRoot, "mypath").getAbsolutePath()
        ),
        14,
        100,
        200,
        4,
        "def test : String",
        "test",
        "DefDef",
        true,
        1
      )
    )
    val coverage = Serializer.deserialize(input, sourceRoot)
    assertEquals(statements, coverage.statements.toList)
  }
  test("coverage should serialize sourcePath relatively") {
    val coverage = Coverage()
    coverage.add(
      Statement(
        Location(
          "org.scoverage",
          "test",
          "org.scoverage.test",
          ClassType.Trait,
          "mymethod",
          new File(sourceRoot, "mypath").getAbsolutePath()
        ),
        14,
        100,
        200,
        4,
        "def test : String",
        "test",
        "DefDef",
        true,
        1
      )
    )
    val expected =
      s"""# Coverage data, format version: ${Constants.CoverageDataFormatVersion}
         |# Statement data:
         |# - id
         |# - source path
         |# - package name
         |# - class name
         |# - class type (Class, Object or Trait)
         |# - full class name
         |# - method name
         |# - start offset
         |# - end offset
         |# - line number
         |# - symbol name
         |# - tree name
         |# - is branch
         |# - invocations count
         |# - is ignored
         |# - description (can be multi-line)
         |# '\f' sign
         |# ------------------------------------------
         |14
         |mypath
         |org.scoverage
         |test
         |Trait
         |org.scoverage.test
         |mymethod
         |100
         |200
         |4
         |test
         |DefDef
         |true
         |1
         |false
         |def test : String
         |\f
         |""".stripMargin
    val writer = new StringWriter()
    val actual = Serializer.serialize(coverage, writer, sourceRoot)
    assertEquals(expected, writer.toString)
  }

  test("coverage should deserialize sourcePath by prefixing cwd") {
    val input =
      s"""# Coverage data, format version: ${Constants.CoverageDataFormatVersion}
         |# Statement data:
         |# - id
         |# - source path
         |# - package name
         |# - class name
         |# - class type (Class, Object or Trait)
         |# - full class name
         |# - method name
         |# - start offset
         |# - end offset
         |# - line number
         |# - symbol name
         |# - tree name
         |# - is branch
         |# - invocations count
         |# - is ignored
         |# - description (can be multi-line)
         |# '\f' sign
         |# ------------------------------------------
         |14
         |mypath
         |org.scoverage
         |test
         |Trait
         |org.scoverage.test
         |mymethod
         |100
         |200
         |4
         |test
         |DefDef
         |true
         |1
         |false
         |def test : String
         |\f
         |""".stripMargin.split(System.lineSeparator()).iterator
    val statements = List(
      Statement(
        Location(
          "org.scoverage",
          "test",
          "org.scoverage.test",
          ClassType.Trait,
          "mymethod",
          new File(sourceRoot, "mypath").getCanonicalPath().toString()
        ),
        14,
        100,
        200,
        4,
        "def test : String",
        "test",
        "DefDef",
        true,
        1
      )
    )
    val coverage = Serializer.deserialize(input, sourceRoot)
    assertEquals(statements, coverage.statements.toList)
  }

  private val specialStatement = Statement(
    Location(
      "org.scoverage.back\\slash",
      "new\nline",
      "org.scoverage.back\\slash.new\nline",
      ClassType.Object,
      "\r\n",
      new File(sourceRoot, "mypath").getCanonicalPath()
    ),
    14,
    100,
    200,
    4,
    "{\n  \"a\\nb\";\n  |c\fd\n}",
    "org.scoverage.Shared.\r\n",
    "Select",
    false,
    1
  )

  // what is written for `specialStatement` after the header
  private val specialLines = List(
    "14",
    "mypath",
    "org.scoverage.back\\\\slash",
    "new\\nline",
    "Object",
    "org.scoverage.back\\\\slash.new\\nline",
    "\\r\\n",
    "100",
    "200",
    "4",
    "org.scoverage.Shared.\\r\\n",
    "Select",
    "false",
    "1",
    "false",
    "{\\n  \"a\\\\nb\";\\n  |c\\fd\\n}",
    "\f"
  )

  private val headerLine =
    s"# Coverage data, format version: ${Constants.CoverageDataFormatVersion}"

  test("coverage should escape characters that would break a line") {
    val coverage = Coverage()
    coverage.add(specialStatement)
    val writer = new StringWriter()
    Serializer.serialize(coverage, writer, sourceRoot)
    val lines =
      writer.toString.split("\r?\n").toList.dropWhile(_.startsWith("#"))
    assertEquals(lines, specialLines)
  }

  test("coverage should unescape characters that would break a line") {
    val coverage = Serializer.deserialize(
      (headerLine :: specialLines).iterator,
      sourceRoot
    )
    assertEquals(coverage.statements.toList, List(specialStatement))
  }

  test("coverage should be deserializable without escaped characters") {
    val input = List(
      headerLine,
      "14",
      "src\\main\\runtime\\Foo.scala",
      "org.scoverage",
      "\\/",
      "Class",
      "org.scoverage.\\/",
      "\\",
      "100",
      "200",
      "4",
      "org.scoverage.\\/.\\",
      "Block",
      "false",
      "1",
      "false",
      "{",
      "  this.\\(1)",
      "}",
      "\f"
    )
    val coverage = Serializer.deserialize(input.iterator, sourceRoot)
    val expected = Statement(
      Location(
        "org.scoverage",
        "\\/",
        "org.scoverage.\\/",
        ClassType.Class,
        "\\",
        new File(sourceRoot, "src\\main\\runtime\\Foo.scala").getCanonicalPath()
      ),
      14,
      100,
      200,
      4,
      "{\n  this.\\(1)\n}",
      "org.scoverage.\\/.\\",
      "Block",
      false,
      1
    )
    assertEquals(coverage.statements.toList, List(expected))
  }

  test("a link to a source file should not be resolved") {
    val root = Files.createTempDirectory("scoverage-root").toRealPath()
    val target = Files.createTempFile("scoverage-cache", "sha256")
    val link = Files.createSymbolicLink(root.resolve("Person.scala"), target)

    val coverage = Coverage()
    coverage.add(
      Statement(
        Location(
          "org.scoverage",
          "test",
          "org.scoverage.test",
          ClassType.Trait,
          "mymethod",
          link.toString
        ),
        14,
        100,
        200,
        4,
        "def test : String",
        "test",
        "DefDef",
        true,
        1
      )
    )

    val writer = new StringWriter()
    Serializer.serialize(coverage, writer, root.toFile)
    val lines = writer.toString.split(System.lineSeparator()).toList
    assert(lines.contains("Person.scala"), lines)

    val result = Serializer.deserialize(lines.iterator, root.toFile)
    assertEquals(result.statements.map(_.source).toList, List(link.toString))
  }
}
