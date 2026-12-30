.DEFAULT_GOAL := ayuda

# PostgreSQL para las pruebas de adaptadores: usan un esquema temporal, no tocan los datos.
PRUEBAS_BD_URL ?= jdbc:postgresql://bd-inventario:5432/inventario?user=inventario&password=inventario_dev
export PRUEBAS_BD_URL

# Maven corre en un contenedor: no hace falta instalarlo. Uso: $(call maven,<servicio>,<objetivos>)
MAVEN_IMAGEN ?= maven:3.9-eclipse-temurin-21
maven = mkdir -p $(HOME)/.m2 && docker run --rm --user $$(id -u):$$(id -g) \
	--network sistema-inventario_default -e PRUEBAS_BD_URL -e HOME=/tmp \
	-v "$(CURDIR)/$(1)":/app -v "$(HOME)/.m2":/m2 -w /app \
	$(MAVEN_IMAGEN) mvn -B -Duser.home=/tmp -Dmaven.repo.local=/m2/repository $(2)

.PHONY: ayuda levantar bajar limpiar logs infra claves-locales validar bd-pruebas pruebas cobertura

ayuda: ## Muestra esta ayuda
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  %-16s %s\n", $$1, $$2}'

levantar: ## Construye y levanta todo el ecosistema en segundo plano
	docker compose up --build -d

bajar: ## Detiene los contenedores (conserva datos)
	docker compose down

limpiar: ## Detiene los contenedores y BORRA volúmenes (BD y claves)
	docker compose down -v

logs: ## Sigue los logs de los dos microservicios
	docker compose logs -f servicio-productos servicio-inventario

infra: claves-locales ## Levanta solo la infraestructura (para `mvn quarkus:dev` en cada servicio)
	docker compose up -d bd-productos bd-inventario redis kafka kafka-topicos

claves-locales: ## Genera claves JWT en ./.claves para ejecución local
	DESTINO_PRIVADA=.claves/privada DESTINO_PUBLICA=.claves/publica sh docker/claves-jwt/generar-claves.sh

validar: ## Valida la sintaxis del docker-compose.yml
	docker compose config -q

bd-pruebas: ## Levanta el PostgreSQL que usan las pruebas de adaptadores
	docker compose up -d --wait bd-inventario

pruebas: bd-pruebas ## Ejecuta las pruebas unitarias de ambos servicios
	$(call maven,servicio-inventario,test)
	$(call maven,servicio-productos,test)

cobertura: bd-pruebas ## Verifica cobertura y copia los informes a docs/cobertura
	$(call maven,servicio-inventario,verify)
	$(call maven,servicio-productos,verify)
	rm -rf docs/cobertura/productos docs/cobertura/inventario
	mkdir -p docs/cobertura
	cp -r servicio-productos/target/site/jacoco docs/cobertura/productos
	cp -r servicio-inventario/target/site/jacoco docs/cobertura/inventario