package sumdu.edu.ua.core;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Архітектурні правила модуля core. */
class CoreArchitectureTest {
  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("sumdu.edu.ua");
  }

  @Test
  void coreShouldNotDependOnServletOrJdbc() {
    noClasses()
        .that().resideInAPackage("..core..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("jakarta.servlet..", "javax.servlet..", "java.sql..", "javax.sql..")
        .because("the domain layer must not know about HTTP or a concrete database")
        .check(classes);
  }

  @Test
  void coreShouldNotDependOnOuterLayers() {
    noClasses()
        .that().resideInAPackage("..core..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..persistence..", "..web..", "..config..")
        .because("dependencies point towards core, never out of it")
        .check(classes);
  }

  @Test
  void servletsShouldResideOnlyInWeb() {
    classes()
        .that().haveSimpleNameEndingWith("Servlet")
        .should().resideInAPackage("..web..")
        .allowEmptyShould(true) // core has no servlets, and that is expected
        .check(classes);
  }

  @Test
  void repositoriesShouldResideOnlyInPersistence() {
    classes()
        .that().haveSimpleNameEndingWith("Repository").or().haveSimpleNameEndingWith("Dao")
        .should().resideInAPackage("..persistence..")
        .allowEmptyShould(true)
        .check(classes);
  }
}
