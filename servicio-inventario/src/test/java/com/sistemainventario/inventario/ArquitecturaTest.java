package com.sistemainventario.inventario;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Hace cumplir en cada build la regla de dependencias de la arquitectura hexagonal (ADR-0002). */
class ArquitecturaTest {

    private static JavaClasses clases;

    @BeforeAll
    static void importarClases() {
        clases = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.sistemainventario.inventario");
    }

    @Test
    @DisplayName("El dominio no depende de la aplicación ni de la infraestructura")
    void dominioNoDependeDeCapasExternas() {
        noClasses().that().resideInAPackage("..dominio..")
                .should().dependOnClassesThat().resideInAnyPackage("..aplicacion..", "..infraestructura..")
                .allowEmptyShould(true)
                .check(clases);
    }

    @Test
    @DisplayName("El dominio no depende de frameworks")
    void dominioNoDependeDeFrameworks() {
        noClasses().that().resideInAPackage("..dominio..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "io.quarkus..", "jakarta..", "org.eclipse.microprofile..",
                        "org.hibernate..", "com.fasterxml..", "org.apache.kafka..")
                .allowEmptyShould(true)
                .check(clases);
    }

    @Test
    @DisplayName("La aplicación no depende de la infraestructura ni de ningún framework")
    void aplicacionNoDependeDeInfraestructura() {
        noClasses().that().resideInAPackage("..aplicacion..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..infraestructura..", "io.quarkus..", "jakarta..", "org.eclipse.microprofile..",
                        "org.hibernate..", "org.apache.kafka..", "com.fasterxml..")
                .allowEmptyShould(true)
                .check(clases);
    }

    @Test
    @DisplayName("Los adaptadores de entrada y de salida no se conocen entre sí")
    void adaptadoresIndependientes() {
        noClasses().that().resideInAPackage("..infraestructura.entrada..")
                .should().dependOnClassesThat().resideInAPackage("..infraestructura.salida..")
                .allowEmptyShould(true)
                .check(clases);
        noClasses().that().resideInAPackage("..infraestructura.salida..")
                .should().dependOnClassesThat().resideInAPackage("..infraestructura.entrada..")
                .allowEmptyShould(true)
                .check(clases);
    }
}
