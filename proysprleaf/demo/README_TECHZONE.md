> **Versión final:** la guía vigente es [GUIA_PROYECTO_FINAL.md](GUIA_PROYECTO_FINAL.md). El contenido siguiente describe el avance anterior; la versión final añade la tabla `consulta`, el historial de compras y los permisos anotados en controladores.

# TechZone: Spring Boot + Thymeleaf + MySQL

## Requisitos

- JDK 21 o superior (versión de compilación: Java 21).
- Maven 3.9+ o `mvnw.cmd` (Windows, necesita internet la primera vez).
- MySQL Server 8.0+ / Workbench.
- El código principal está en `src/main/java/com/example/demo` y las vistas están en `src/main/resources/templates`.
- **No se incluye ninguna contraseña predeterminada.**

## Paso 1. Importar la base de datos

En MySQL Workbench abre `database/techzone_completo_equipo.sql` y ejecuta todo el script. Este crea `techzone`, las tablas `rol`, `usuario`, `categoria`, `producto`, `boleta`, `detalle_boleta`, tres roles, cuatro categorías y dieciséis productos. Para validar JPA se espera la estructura **exacta** del SQL. En una base de datos antigua con tablas distintas, `CREATE TABLE IF NOT EXISTS` no las repara: realiza una migración o usa una base nueva, sin borrar datos que quieras conservar.

Recomendación: crea un usuario de BD específico con permisos para techzone, desde una sesión de DBA:

```sql
CREATE USER IF NOT EXISTS 'techzone_app'@'localhost' IDENTIFIED BY 'UNA_CLAVE_UNICA_ELEGIDA_POR_TI';
GRANT SELECT, INSERT, UPDATE, DELETE ON techzone.* TO 'techzone_app'@'localhost';
```

## Paso 2. Variables en Windows PowerShell

En **cada terminal** donde ejecutes Spring Boot:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/techzone?useSSL=false&allowPublicKeyRetrieval=true'
$env:DB_USER = 'techzone_app'
$env:DB_PASSWORD = 'TU_CONTRASENA_MYSQL'
cd demo
.\mvnw.cmd spring-boot:run
```

Los comandos están escritos suponiendo que estás en la carpeta superior `proysprleaf`; si ya estás en `demo`, omite `cd demo`. En macOS/Linux usa `export DB_USER=...`, `export DB_PASSWORD=...` y `./mvnw spring-boot:run`. El archivo `.env.example` es **solo referencia**; Spring Boot no carga `.env` automáticamente. No compartas la contraseña real en Git o capturas.

Si MySQL ya tiene credenciales distintas, ajusta DB_USER / DB_PASSWORD localmente. Al iniciar, `ddl-auto=validate` verifica las tablas; no modifica datos automáticamente.

## Paso 3. Navegar y cuentas

- Catálogo: http://localhost:8080/productos
- Crear cuenta / iniciar sesión: http://localhost:8080/Cuenta
- Carrito: http://localhost:8080/carrito
- Confirmar pedido (requiere login): http://localhost:8080/pago
- Gestión de productos: http://localhost:8080/vendedor/gestion_productos
- Panel: http://localhost:8080/panel_roles

Todo usuario nuevo tiene rol `CLIENTE` por seguridad. El administrador de la base puede **promocionar un usuario previamente registrado** a `VENDEDOR` o `ADMINISTRADOR` (cambia el correo ejemplo):

```sql
UPDATE usuario
SET id_rol = (SELECT id_rol FROM rol WHERE descripcion_rol = 'ADMINISTRADOR')
WHERE correo = 'correo.registrado@ejemplo.com';
```

Vuelve a iniciar sesión tras cambiar el rol. Nunca concedas roles privilegiados desde el formulario público. Para ventas asistidas, el vendedor debe ingresar el **correo de un cliente ya registrado**.

## Flujo de compra y seguridad

1. La interfaz carga precios y stock de `GET /api/productos`; el carrito en localStorage es solo una lista temporal.
2. Al confirmar, `POST /api/compras` envía solamente los IDs y cantidades.
3. El servidor usa el usuario autenticado en **HttpSession** y obtiene cada producto con bloqueo `PESSIMISTIC_WRITE` en transacción.
4. El servidor comprueba producto activo, cantidad y stock; toma los precios vigentes en MySQL, descuenta stock y persiste boleta y detalles de forma atómica.
5. Si una línea falla, se revierte la transacción completa. Los bloqueos se solicitan siempre por ID ascendente.
6. El total suma los productos y S/15 de envío para subtotal menor que S/300; envío gratis desde S/300.

`GET /api/ventas` (personal autorizado) presenta boletas reales. `POST /api/ventas` crea una venta asistida para el correo de un usuario registrado. Ambos están protegidos por rol, igual que `/panel_roles` y `/vendedor/**`. `/pago` y `/api/compras` están reservados para cuentas CLIENTE; los usuarios VENDEDOR y ADMINISTRADOR deben usar las funciones de gestión. Las solicitudes que escriben requieren un token CSRF de la sesión, obtenido de `GET /api/auth/sesion`. Las claves nuevas se almacenan mediante **PasswordEncoder PBKDF2 de Spring Security**, nunca en texto plano; se aceptan los hashes PBKDF2$ del avance anterior. No hay claves demo automáticas. La cadena de Spring Security y @PreAuthorize restringen los permisos; CuentaVigenteFilter invalida sesiones cuando cambia el estado o rol en BD. Ver GUIA_PROYECTO_FINAL.md.

**Limitaciones declaradas:** confirmar pedidos no significa pago real; no existe pasarela de tarjeta, Yape o Plin. El esquema de seis tablas original no registra qué vendedor realizó cada venta asistida ni permite asignar estados distintos sin una función nueva; el panel muestra todas las boletas con su estado `CONFIRMADA`, sin edición de estados. No hay almacenamiento de dirección/entrega. La validación de MySQL y las pruebas de concurrencia real deben ejecutarse con un servidor MySQL disponible.

## Probar

```powershell
.\mvnw.cmd test
```

Pruebas unitarias incluidas: servicio de compra (total, descuento, stock insuficiente, inactivo, duplicados), producto vendido/categoría inexistente, cadena de Spring Security, roles, autenticación y CSRF. Para una verificación funcional con MySQL:

1. Registrar cliente A; entrar con él y agregar un producto con stock 10.
2. Confirmar 2 unidades. Esperar una boleta, un detalle y stock 8.
3. En Workbench: `SELECT * FROM boleta ORDER BY id_boleta DESC;` y `SELECT * FROM detalle_boleta ORDER BY id_detalle DESC;`.
4. Cambiar precio en Workbench, cargar el carrito antiguo y comprobar que se actualiza antes de enviar. Intentar comprar un producto inactivo.
5. Como CLIENTE, abrir `/panel_roles` o `/api/ventas` y esperar 403. Sin sesión, `/pago` redirige a Cuenta y la API de compras responde 401.
6. Intentar eliminar un producto vendido; la aplicación debe sugerir desactivarlo.
7. **Concurrencia (manual con MySQL):** poner stock=1, preparar dos sesiones autenticadas, enviar simultáneamente una compra de 1 unidad cada una; exactamente una debe confirmar, la otra recibirá error de stock, y el stock final debe ser 0. Utilizar token CSRF distinto en cada sesión y revisar que solo se creó una boleta. No se ha verificado este escenario aquí.

## Endpoints

| Acción | Método / URL | Acceso |
|---|---|---|
| Registro | POST `/api/auth/registro` | Público, CSRF |
| Login/logout | POST `/api/auth/login`, `/api/auth/logout` | Sesión, CSRF |
| Consultar sesión / CSRF | GET `/api/auth/sesion` | Público |
| Catálogo vivo | GET `/api/productos` | Público |
| Comprar | POST `/api/compras` | CLIENTE, CSRF |
| Ventas reales | GET `/api/ventas` | Vendedor/admin |
| Venta asistida | POST `/api/ventas` | Vendedor/admin, CSRF |
| CRUD productos | `/vendedor/gestion_productos/**` | Vendedor/admin, CSRF en POST |

## Diagrama de arquitectura

```mermaid
flowchart LR
    Navegador[Thymeleaf y JavaScript] -->|Sesión HTTP y CSRF| Controladores[Controladores MVC y API]
    Controladores --> Servicios[VentaService y ProductoService]
    Servicios --> Repositorios[Spring Data JPA]
    Repositorios --> MySQL[(MySQL / InnoDB)]
```

Relaciones: `Rol 1:N Usuario`, `Categoria 1:N Producto`, `Usuario 1:N Boleta`, `Boleta 1:N DetalleBoleta`, `Producto 1:N DetalleBoleta`.
