package sumdu.edu.ua.web;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Архітектурні правила модуля web (версія на Javalin). */
class WebArchitectureTest {
  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("sumdu.edu.ua");
  }

  @Test
  void webShouldNotDependOnPersistence() {
    noClasses()
        .that().resideInAPackage("..web..")
        .should().dependOnClassesThat()
        .resideInAPackage("..persistence..")
        .because("web talks only to services and ports from core")
        .check(classes);
  }

  @Test
  void webShouldNotUseJdbcDirectly() {
    noClasses()
        .that().resideInAPackage("..web..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("java.sql..", "javax.sql..", "org.h2..")
        .check(classes);
  }

  @Test
  void webShouldNotUseServletApiDirectly() {
    noClasses()
        .that().resideInAPackage("..web..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("jakarta.servlet..", "javax.servlet..")
        .because("HTTP is handled through Javalin Context, not HttpServletRequest/Response")
        .check(classes);
  }

  @Test
  void controllersShouldResideOnlyInWeb() {
    classes()
        .that().haveSimpleNameEndingWith("Controller").or().haveSimpleNameEndingWith("Servlet")
        .should().resideInAPackage("..web..")
        .check(classes);
  }

  @Test
  void repositoriesShouldResideOnlyInPersistence() {
    classes()
        .that().haveSimpleNameEndingWith("Repository").or().haveSimpleNameEndingWith("Dao")
        .should().resideInAPackage("..persistence..")
        .check(classes);
  }

  @Test
  void coreShouldNotDependOnServletOrJdbc() {
    noClasses()
        .that().resideInAPackage("..core..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("jakarta.servlet..", "javax.servlet..", "java.sql..", "javax.sql..")
        .check(classes);
  }
}
