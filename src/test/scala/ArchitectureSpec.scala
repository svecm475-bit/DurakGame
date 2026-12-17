import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import org.scalatest.funsuite.AnyFunSuite
import java.nio.file.{Files, Path}
import java.util.jar.JarFile
import scala.util.Using
import scala.jdk.CollectionConverters.*

class ArchitectureSpec extends AnyFunSuite {
  // Import the entire production output, including the default package and Scala companions.
  private val production = {
    val output = Path.of(classOf[DurakModule].getProtectionDomain.getCodeSource.getLocation.toURI)
    val importer = new ClassFileImporter()
    // sbt can load classes from a directory or a packaged JAR (Stryker4s).
    if (Files.isDirectory(output)) importer.importPath(output)
    else Using.resource(new JarFile(output.toFile))(jar => importer.importJar(jar))
  }

  private val components = List("model", "controller", "view", "command", "util", "shared")

  test("production includes entry points, companions and every component implementation") {
    val names = production.asScala.map(_.getName).toSet
    assert(names.contains("main") && names.contains("DurakModule"))
    assert(names.contains("DurakApplication$") && names.contains("model.GameInterface$"))
    assert(!names.contains("ArchitectureSpec"))
    components.foreach { component =>
      assert(names.exists(_.startsWith(s"$component.impl.")), component)
    }
  }

  private def forbid(source: String, target: String): Unit =
    noClasses().that().resideInAPackage(s"$source..")
      .should().dependOnClassesThat().resideInAPackage(s"$target..")
      .check(production)

  test("model is independent of controller") { forbid("model", "controller") }
  test("model is independent of view") { forbid("model", "view") }
  test("controller is independent of view") { forbid("controller", "view") }
  test("view never accesses model directly") { forbid("view", "model") }
  test("view cannot bypass controller through commands") { forbid("view", "command") }

  test("shared data and observer utilities cannot provide a shortcut to game logic") {
    noClasses().that().resideInAnyPackage("shared..", "util..")
      .should().dependOnClassesThat().resideInAnyPackage("model..", "command..", "controller..", "view..")
      .check(production)
  }

  components.foreach { component =>
    test(s"only $component can access $component.impl") {
      noClasses().that().resideOutsideOfPackage(s"$component..")
        .should().dependOnClassesThat().resideInAPackage(s"$component.impl..")
        .check(production)
    }
  }

  test("top-level components have no dependency cycles") {
    slices().matching("(*)..").should().beFreeOfCycles().check(production)
  }
}
