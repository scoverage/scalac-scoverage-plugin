package scoverage.reporter

import java.io.File
import java.nio.file.Path

import scoverage.domain.SourcePath

class BaseReportWriter(
    sourceDirectories: Seq[File],
    outputDir: File,
    sourceEncoding: Option[String]
) {

  // Source directories in canonical form
  private val sourceRoots: Seq[Path] =
    sourceDirectories.filter(_.isDirectory).map(_.getCanonicalFile.toPath)

  /** Converts absolute path to relative one if any of the source directories is it's parent.
    *
    * @param src absolute file path
    */
  def relativeSource(src: String): String = {
    val file = new File(src)
    // A link to the file itself is not resolved, because its target can be
    // outside of all source directories and have an unrelated name (#847).
    relativize(SourcePath(file))
      .orElse(relativize(file.getCanonicalFile))
      .getOrElse {
        val fmtSourcePaths: String = sourceRoots.mkString("'", "', '", "'")
        throw new RuntimeException(
          s"No source root found for '$src' (source roots: $fmtSourcePaths)"
        )
      }
  }

  private def relativize(file: File): Option[String] = {
    val path = file.toPath
    sourceRoots
      .find(root => path.startsWith(root))
      .map(_.relativize(path).toString)
  }

}
