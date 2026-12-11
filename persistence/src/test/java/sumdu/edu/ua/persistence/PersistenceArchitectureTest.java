package sumdu.edu.ua.persistence;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Архітектурні правила модуля persistence. */
class PersistenceArchitectureTest {
  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("sumdu.edu.ua");
  }

  @Test
  void repositoriesShouldResideOnlyInPersistence() {
    classes()
        .that().haveSimpleNameEndingWith("Repository").or().haveSimpleNameEndingWith("Dao")
        .should().resideInAPackage("..persistence..")
        .check(classes);
  }

  @Test
  void repositoriesShouldImplementCorePorts() {
    classes()
        .that().resideInAPackage("..persistence..").and().haveSimpleNameEndingWith("Repository")
        .should().implement(com.tngtech.archunit.base.DescribedPredicate.describe(
            "a port from core",
            (com.tngtech.archunit.core.domain.JavaClass c) -> c.getPackageName().endsWith(".core.port")))
        .check(classes);
  }

  @Test
  void persistenceShouldNotDependOnWeb() {
    noClasses()
        .that().resideInAPackage("..persistence..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..web..", "..config..", "jakarta.servlet..")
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

  @Test
  void servletsShouldResideOnlyInWeb() {
    classes()
        .that().haveSimpleNameEndingWith("Servlet")
        .should().resideInAPackage("..web..")
        .allowEmptyShould(true)
        .check(classes);
  }
}
