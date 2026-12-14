package sumdu.edu.ua.persistence;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

/** Архітектурні правила модуля persistence (версія на JPA). */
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
  void repositoriesAreSpringDataInterfaces() {
    classes()
        .that().resideInAPackage("..persistence.repository..").and().haveSimpleNameEndingWith("Repository")
        .should().beInterfaces()
        .andShould().beAssignableTo(JpaRepository.class)
        .check(classes);
  }

  @Test
  void adaptersImplementCorePorts() {
    classes()
        .that().resideInAPackage("..persistence.adapter..").and().haveSimpleNameEndingWith("Adapter")
        .should().implement(DescribedPredicate.describe(
            "a port from core", (JavaClass c) -> c.getPackageName().endsWith(".core.port")))
        .check(classes);
  }

  @Test
  void entitiesResideInEntityPackage() {
    classes()
        .that().areAnnotatedWith(Entity.class)
        .should().resideInAPackage("..persistence.entity..")
        .andShould().haveSimpleNameEndingWith("Entity")
        .check(classes);
  }

  @Test
  void noJdbcInAnyModule() {
    noClasses()
        .should().dependOnClassesThat()
        .resideInAnyPackage("java.sql..", "javax.sql..", "org.h2..")
        .because("all data access goes through JPA/Hibernate and Spring Data")
        .check(classes);
  }

  @Test
  void persistenceShouldNotDependOnWeb() {
    noClasses()
        .that().resideInAPackage("..persistence..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..web..", "sumdu.edu.ua.config..", "jakarta.servlet..")
        .check(classes);
  }

  @Test
  void entitiesDoNotLeakOutOfPersistence() {
    noClasses()
        .that().resideOutsideOfPackage("..persistence..")
        .should().dependOnClassesThat()
        .resideInAPackage("..persistence.entity..")
        .check(classes);
  }
}
