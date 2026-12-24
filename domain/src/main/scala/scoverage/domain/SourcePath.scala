package scoverage.domain

import java.io.File
import java.nio.file.Files

object SourcePath {

  /** The path that identifies a source file.
    *
    * This is the canonical path, except when the file itself is a symbolic
    * link. Then only its directory is resolved and the name of the link is
    * kept. The target of such a link can be outside of all source directories
    * and have an unrelated name, for example when a build tool links generated
    * sources into its cache (#847).
    */
  def apply(file: File): File = {
    val absolute = file.getAbsoluteFile
    if (Files.isSymbolicLink(absolute.toPath))
      Option(absolute.getParentFile).fold(absolute) { parent =>
        new File(parent.getCanonicalFile, absolute.getName)
      }
    else absolute.getCanonicalFile
  }
}
