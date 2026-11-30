# citas-cliente-api

Web services del **Cliente** del centro de terapias (Spring Boot · Java 21 · base `citas_db`).
El equipo construye todo el código siguiendo su guía.

Ramas: `rama-1-login-registro`, `rama-2-catalogo`, `rama-3-reservas`, `rama-4-cambios`.

## Ejecutar en la PC (perfil dev, MySQL de XAMPP)

1. XAMPP: Start en Apache y MySQL. phpMyAdmin → Importar → `database/citas_db.sql`.
2. `.\mvnw spring-boot:run` y abrir http://localhost:8080/

## Ejecutar en Codespaces (perfil demo, H2 en memoria)

Code → Codespaces → crear sobre la rama. Arranca solo. Puerto 8080 en **Public**.

> El login compara contraseñas en texto plano solo para aprender (todos los usuarios de prueba: `Clave123`).
