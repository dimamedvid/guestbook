package sumdu.edu.ua.web;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.servlet.http.HttpServlet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

/** Архітектурні правила модуля web (версія на Spring MVC). */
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
  void servletsAreReplacedByControllers() {
    noClasses()
        .should().beAssignableTo(HttpServlet.class)
        .because("HTTP is handled by Spring MVC controllers through DispatcherServlet")
        .check(classes);
  }

  @Test
  void controllersResideInWebControllerPackage() {
    classes()
        .that().areAnnotatedWith(RestController.class).or().areAnnotatedWith(Controller.class)
        .should().resideInAPackage("..web.controller..")
        .andShould().haveSimpleNameEndingWith("Controller")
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
  void coreShouldStayFreeOfSpring() {
    noClasses()
        .that().resideInAPackage("..core..")
        .should().dependOnClassesThat()
        .resideInAPackage("org.springframework..")
        .because("core services become beans through @Bean in ServiceConfig, not through annotations")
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
