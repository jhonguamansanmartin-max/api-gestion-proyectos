# API de Gestión de Proyectos

API REST para administrar proyectos, tareas y empleados, con autenticación JWT y permisos por rol.

**Tecnologías:** Java 21, Spring Boot 3, Spring Security, Spring Data JPA, Hibernate, PostgreSQL, JWT, BCrypt, JUnit 5, Maven

## Qué resuelve

- Registro e inicio de sesión con contraseñas cifradas con BCrypt
- Tokens JWT que caducan en 1 hora
- Cierre de sesión real: el token queda en una lista negra y deja de funcionar
- Permisos por rol: `USER` consulta y `ADMIN` también crea, edita y elimina
- Relaciones entre proyectos, tareas y empleados (uno a muchos y muchos a muchos)

## Arquitectura

```
Cliente -> Filtro JWT -> Controller -> Service -> Repository -> PostgreSQL
```

| Carpeta | Responsabilidad |
|---|---|
| `controllers` | Rutas HTTP y respuestas |
| `services` | Lógica de la aplicación |
| `repositories` | Acceso a datos con Spring Data JPA |
| `entidades` | Modelo de la base de datos |
| `security` | Filtro JWT, generación de tokens y reglas de acceso |

## Rutas

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/auth/registrar` | Público |
| POST | `/api/auth/login` | Público |
| POST | `/api/auth/logout` | Con sesión |
| GET | `/api/auth/perfil` | Con sesión |
| GET | `/api/proyectos/`, `/api/proyectos/{id}` | Con sesión |
| POST, PUT, DELETE | `/api/proyectos/` | ADMIN |
| GET | `/api/empleados/`, `/api/empleados/{id}` | Con sesión |
| POST, PUT, DELETE | `/api/empleados/` | ADMIN |
| GET | `/api/tareas/` | Con sesión |
| POST | `/api/tareas/` | ADMIN |

`PUT` y `DELETE` llevan el identificador al final, por ejemplo `/api/proyectos/1`.

## Cómo ejecutarla

Necesitas Java 21, Maven y PostgreSQL.

1. Crea la base de datos:
   ```sql
   CREATE DATABASE proyectos_db;
   ```
2. Define las variables de entorno que están en `.env.example`. `DB_PASSWORD` y `JWT_SECRET` son obligatorias. Con `ADMIN_USERNAME` y `ADMIN_PASSWORD` se crea el primer administrador.
3. Inicia la aplicación:
   ```
   mvn spring-boot:run
   ```

La API queda en `http://localhost:8080`.

## Ejemplo

```
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"ana","password":"tu_clave"}'
```

Usa el token de la respuesta en las demás rutas, con la cabecera `Authorization: Bearer <token>`.

## Pruebas

```
mvn test
```

Usan una base H2 en memoria, así que no necesitan PostgreSQL. Verifican el acceso sin token, los tokens inválidos, los permisos por rol y el cierre de sesión.

## Autor

Jhon Guamán, desarrollador Full-Stack en Quito, Ecuador. [LinkedIn](https://www.linkedin.com/in/jhon-guaman-sanmartin-144128189/)
