package scoverage

import java.nio.file.Files
import java.nio.file.Path

import munit.FunSuite

class IncrementalCoverageTest extends FunSuite {

  case class Compilation(basePath: java.io.File, code: String) {
    val coverageFile = serialize.Serializer.coverageFile(basePath)
    val compiler = ScoverageCompiler(basePath = basePath)

    val file = compiler.writeCodeSnippetToTempFile(code)
    compiler.compileSourceFiles(file)
    compiler.assertNoErrors()

    val coverage = serialize.Serializer.deserialize(coverageFile, basePath)
  }

  test(
    "should keep coverage from previous compilation when compiling incrementally"
  ) {
    val basePath = ScoverageCompiler.tempBasePath()

    val compilation1 =
      Compilation(basePath, """object First { def test(): Int = 42 }""")

    locally {
      val sourceFiles = compilation1.coverage.files.map(_.source).toSet
      assertEquals(sourceFiles, Set(compilation1.file.getCanonicalPath))
    }

    val compilation2 =
      Compilation(
        basePath,
        """object Second { def test(): String = "hello" }"""
      )

    locally {
      val sourceFiles = compilation2.coverage.files.map(_.source).toSet
      assertEquals(
        sourceFiles,
        Set(compilation1.file, compilation2.file).map(_.getCanonicalPath)
      )
    }
  }

  test(
    "should not keep coverage from previous compilation if the source file was deleted"
  ) {
    val basePath = ScoverageCompiler.tempBasePath()

    val compilation1 =
      Compilation(basePath, """object First { def test(): Int = 42 }""")

    locally {
      val sourceFiles = compilation1.coverage.files.map(_.source).toSet

      assertEquals(sourceFiles, Set(compilation1.file.getCanonicalPath))
    }

    compilation1.file.delete()

    val compilation2 = Compilation(basePath, "")

    locally {
      val sourceFiles = compilation2.coverage.files.map(_.source).toSet
      assertEquals(sourceFiles, Set.empty[String])
    }
  }

  test(
    "should not keep coverage from previous compilation if the source file was compiled again"
  ) {
    val basePath = ScoverageCompiler.tempBasePath()

    val compilation1 =
      Compilation(basePath, """object First { def test(): Int = 42 }""")

    reporter.IOUtils.writeToFile(
      compilation1.file,
      """object Second { def test(): String = "hello" }""",
      None
    )

    val coverageFile = serialize.Serializer.coverageFile(basePath)
    val compiler = ScoverageCompiler(basePath = basePath)

    compiler.compileSourceFiles(compilation1.file)
    compiler.assertNoErrors()

    val coverage = serialize.Serializer.deserialize(coverageFile, basePath)

    locally {
      val classNames = coverage.statements.map(_.location.className).toSet
      assertEquals(
        classNames,
        Set("Second"),
        s"First class should not be in coverage, but found: ${classNames.mkString(", ")}"
      )
    }
  }

  test("should support line breaks in symbol names") {
    val basePath = ScoverageCompiler.tempBasePath()

    val compilation1 = Compilation(
      basePath,
      """object First {
        |  val `\r\n` = "1"
        |  def test(): String = `\r\n`
        |}""".stripMargin
    )

    assert(
      compilation1.coverage.statements
        .exists(_.symbolName.endsWith("First.\r\n"))
    )

    // reads the coverage of the first compilation again
    val compilation2 =
      Compilation(basePath, """object Second { def test(): Int = 42 }""")

    val classNames =
      compilation2.coverage.statements.map(_.location.className).toSet
    assertEquals(classNames, Set("First", "Second"))
  }

  private class LinkedSource {
    val basePath = ScoverageCompiler.tempBasePath().getCanonicalFile
    Files.createDirectories(basePath.toPath)
    val coverageFile = serialize.Serializer.coverageFile(basePath)
    val link = basePath.toPath.resolve("Person.scala")
    private val cache =
      Files.createTempDirectory("scoverage-cache").toRealPath()

    def target(name: String): Path = cache.resolve(name)

    def compile(name: String, code: String) = {
      reporter.IOUtils.writeToFile(target(name).toFile, code, None)
      Files.deleteIfExists(link)
      Files.createSymbolicLink(link, target(name))

      val compiler = ScoverageCompiler(basePath = basePath)
      compiler.compileSourceFiles(link.toFile)
      compiler.assertNoErrors()

      serialize.Serializer.deserialize(coverageFile, basePath)
    }
  }

  test(
    "should replace coverage of a symlinked source when the link target changes"
  ) {
    val source = new LinkedSource
    source.compile("sha256-1", "object First { def test(): Int = 42 }")
    val coverage =
      source.compile("sha256-2", "object Second { def test(): Int = 43 }")

    assertEquals(
      coverage.files.map(_.source).toSet,
      Set(source.link.toString)
    )
    assertEquals(
      coverage.statements.map(_.location.className).toSet,
      Set("Second")
    )
  }

  test(
    "should replace coverage of a symlinked source written with its resolved path"
  ) {
    val source = new LinkedSource
    source.compile("sha256-1", "object First { def test(): Int = 42 }")
    // On Windows, Java resolves links only from version 24
    assume(
      source.link.toFile.getCanonicalFile == source.target("sha256-1").toFile
    )

    // Older versions resolved the link before they wrote the path
    val resolved =
      source.basePath.toPath.relativize(source.target("sha256-1")).toString
    val lines = Files.readAllLines(source.coverageFile.toPath)
    lines.replaceAll(line => if (line == "Person.scala") resolved else line)
    Files.write(source.coverageFile.toPath, lines)

    val coverage =
      source.compile("sha256-1", "object First { def test(): Int = 42 }")

    assertEquals(
      coverage.files.map(_.source).toSet,
      Set(source.link.toString)
    )
  }
}
