package scoverage.reporter

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

import munit.FunSuite

class BaseReportWriterTest extends FunSuite {

  private def tempDir(): Path =
    Files.createTempDirectory("scoverage-writer").toRealPath()

  private def createFile(path: Path): Path = {
    Files.createDirectories(path.getParent)
    Files.createFile(path)
  }

  // On Windows, Java resolves directory links only from version 24
  private def assumeResolved(link: Path, target: Path): Unit =
    assume(link.toFile.getCanonicalFile == target.toFile)

  private def relativeSource(root: Path, source: Path): String =
    new BaseReportWriter(Seq(root.toFile), new File("."), None)
      .relativeSource(source.toString)

  test("should keep the name of a file linked from outside the source root") {
    val dir = tempDir()
    val cached = createFile(dir.resolve("cache/sha256-1"))
    val root = Files.createDirectories(dir.resolve("src"))
    val link = Files.createSymbolicLink(root.resolve("Person.scala"), cached)

    assertEquals(relativeSource(root, link), "Person.scala")
  }

  test("should match when only one side has its directory link resolved") {
    val dir = tempDir()
    val source = createFile(dir.resolve("real/A.scala"))
    val real = source.getParent
    val link = Files.createSymbolicLink(dir.resolve("link"), real)
    assumeResolved(link, real)

    assertEquals(relativeSource(link, source), "A.scala")
    assertEquals(relativeSource(real, link.resolve("A.scala")), "A.scala")
  }

  test("should keep a linked file name when only one side is resolved") {
    val dir = tempDir()
    val cached = createFile(dir.resolve("cache/sha256-1"))
    val real = Files.createDirectories(dir.resolve("real"))
    val source = Files.createSymbolicLink(real.resolve("Person.scala"), cached)
    val link = Files.createSymbolicLink(dir.resolve("link"), real)
    assumeResolved(link, real)

    assertEquals(relativeSource(link, source), "Person.scala")
  }

  test("should not match a directory that only shares a name prefix") {
    val dir = tempDir()
    val root = Files.createDirectories(dir.resolve("src"))
    val source = createFile(dir.resolve("src2/A.scala"))

    val error = intercept[RuntimeException](relativeSource(root, source))
    assert(error.getMessage.startsWith("No source root found for"))
  }
}
