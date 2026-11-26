# TechZone — proyecto final con Spring Security

## 1. Ejecutar en Windows

1. Descomprimir el ZIP. Abrir la carpeta `proysprleaf/demo` en VS Code (es la que contiene `pom.xml`). Requisitos: Java 21 o superior, MySQL 8 o superior y acceso a Maven Central para la primera descarga. Se conserva Spring Boot 4.1.1 del proyecto original.
2. En MySQL Workbench, si es una instalación nueva, ejecutar `database/techzone_completo_equipo.sql`. Si ya se usaba la misma base del avance 3, ejecutar `database/migracion_final.sql` para crear la nueva tabla `consulta` sin borrar productos ni usuarios. El script completo también incorpora dicha tabla. Si la estructura anterior es diferente, hacer copia de seguridad y corregirla antes de arrancar.
3. En la terminal PowerShell, dentro de `demo`:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/techzone?useSSL=false&allowPublicKeyRetrieval=true'
$env:DB_USER = 'root'
$env:DB_PASSWORD = 'REEMPLAZAR_POR_TU_CLAVE_MYSQL'
.\mvnw.cmd spring-boot:run
```

Si ya tienen un usuario `techzone_app`, usar ese usuario en vez de root. No escribir la contraseña real en archivos compartidos. Si el wrapper no descarga Maven y ya se tiene Maven instalado, usar `mvn spring-boot:run`.

4. Abrir http://localhost:8080/ o http://localhost:8080/index.
5. Para ejecutar pruebas: ` .\mvnw.cmd test`.

## 2. Preparar las tres cuentas de sustentación

Crear tres cuentas distintas desde `/Cuenta`, con correos de ejemplo `cliente@techzone.test`, `vendedor@techzone.test` y `admin@techzone.test`. Elegir contraseñas propias que tengan al menos ocho caracteres, letras y números; las cuentas se registran con CLIENTE. Ejecutar en Workbench, después de registrarlas:

```sql
USE techzone;
UPDATE usuario SET id_rol = (SELECT id_rol FROM rol WHERE descripcion_rol='VENDEDOR')
WHERE correo='vendedor@techzone.test';
UPDATE usuario SET id_rol = (SELECT id_rol FROM rol WHERE descripcion_rol='ADMINISTRADOR')
WHERE correo='admin@techzone.test';
SELECT u.correo, r.descripcion_rol, u.activo
FROM usuario u JOIN rol r ON r.id_rol=u.id_rol;
```

No hay claves por defecto ni selección pública de rol. Si usan otros correos, reemplazarlos en el SQL. Abrir tres sesiones independientes o cerrar sesión entre las demostraciones.

## 3. Matriz de permisos (criterio 6)

| Función | Visitante | Cliente | Vendedor | Administrador |
|---|---|---|---|---|
| Inicio, catálogo, contacto y carrito local | Sí | Sí | Sí | Sí |
| Confirmar pedido /api/compras | No | Sí | No | No |
| Historial propio /mis-compras | No | Sí | No | No |
| Panel de gestión | No | No | Sí | Sí |
| Registrar venta asistida y listar ventas | No | No | Sí | Sí |
| Crear/editar/activar/desactivar productos | No | No | Sí | Sí |
| Eliminar producto sin ventas asociadas | No | No | No | Sí |
| Revisar consultas de contacto | No | No | No | Sí |

Se respetan los permisos de gestión que ya existían en el avance; el administrador conserva el acceso a ventas asistidas que tenía su API. Se incorpora historial exclusivo del cliente y consultas exclusivas del administrador. El menú oculta opciones que no corresponden al rol; el control real se aplica mediante `SecurityFilterChain` y `@PreAuthorize` de Spring Security. `CuentaVigenteFilter` comprueba el estado y el rol de la cuenta en MySQL y revoca la sesión si cambian. El permiso específico de eliminación exige ADMINISTRADOR tanto en la cadena de filtros como en el método. No se confía en el rol enviado desde JavaScript, ni en un identificador de comprador proporcionado por el navegador. La API devuelve 401 cuando no hay sesión y 403 cuando el rol no tiene autorización. Las vistas protegidas redirigen a Cuenta si no hay sesión. Los POST requieren el token CSRF; el inicio de sesión renueva la sesión y el logout la invalida. Las nuevas contraseñas se protegen con el PasswordEncoder PBKDF2 oficial de Spring Security; el adaptador acepta también los hashes PBKDF2$ anteriores. No se requiere cambiar las cuentas existentes.

### Componentes de Spring Security

La configuración está en `src/main/java/com/example/demo/seguridad/`.

| Componente | Implementación |
|---|---|
| SecurityFilterChain | SecurityConfig: rutas públicas, roles, CSRF, sesión, logout, 401/403 |
| AuthenticationManager y DaoAuthenticationProvider | SecurityConfig: autentican correo y contraseña |
| UserDetailsService | TechZoneUserDetailsService: obtiene usuario y rol con UsuarioRepository |
| UserDetails y GrantedAuthority | TechZoneUserDetails: identidad y ROLE_CLIENTE, ROLE_VENDEDOR o ROLE_ADMINISTRADOR |
| PasswordEncoder | DelegatingPasswordEncoder con PBKDF2 de Spring y adaptador para hashes anteriores |
| SecurityContextHolder y SecurityContextRepository | AuthController: establece contexto y lo guarda en HttpSession |
| SessionAuthenticationStrategy | Renueva identificador de sesión y token CSRF al iniciar sesión |
| @EnableMethodSecurity y @PreAuthorize | Controladores: restricciones por método |
| @AuthenticationPrincipal | CompraController y PortalController: identidad del comprador obtenida del servidor |
| CuentaVigenteFilter | Revoca sesión si el rol, correo o estado activo cambia en MySQL |
| VistaUsuarioAdvice | Expone solo datos públicos al modelo Thymeleaf |

Se conserva el login JSON porque el frontend usa fetch. No hay login HTTP Basic, JWT ni formulario predeterminado de Spring. No se necesitan para este proyecto con sesión. Los interceptores de seguridad anteriores fueron retirados. Los formularios Thymeleaf con `th:action` reciben el token CSRF de Spring y el cliente JavaScript lo obtiene desde `/api/auth/sesion` para enviarlo por `X-CSRF-TOKEN`. El logout lo procesa el filtro oficial de Spring Security. Referencia: https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html

## 4. Validaciones del servidor (criterio 5)

| Formulario | Validación | Archivo principal |
|---|---|---|
| Registro | Nombres y apellidos, formato y longitud del correo, contraseña de 8 a 72 caracteres con letras y números, confirmación, aceptación, correo único, rol CLIENTE | AuthController.java |
| Login | Correo válido, campos obligatorios, longitud y credenciales correctas, usuario activo | AuthController.java |
| Productos | Nombre obligatorio, precio positivo con hasta 2 decimales, stock entero de 0 a 1 000 000, categoría existente, ruta de imagen local y tamaños de texto | Producto.java, ProductoController.java, ProductoService.java |
| Compra | Lista no vacía (máx. 50), ID positivo, cantidad entera 1–1000, sin duplicados, producto activo, stock y precio vigentes | CompraController.java, VentaService.java |
| Venta asistida | Correo de cliente registrado y activo, mismas reglas de cantidad y stock | CompraController.java, VentaService.java |
| Contacto | Nombres, correo, asunto 5–60, consulta 10–500; guarda en MySQL solamente si es válida | ContactoController.java, Consulta.java |

Se usa `spring-boot-starter-validation`, anotaciones Jakarta (`@NotBlank`, `@Email`, `@Size`, `@Min`, `@Max`, `@Positive`, `@DecimalMin`, `@Digits`, `@Pattern`, `@AssertTrue`) y `@Valid` en controladores y líneas anidadas. En MVC, `BindingResult` conserva el formulario y muestra errores con `th:errors`. En las API, `ValidacionApiHandler` devuelve HTTP 400 con `mensaje` y `errores` por campo. Los servicios validan además reglas dependientes de la BD y las operaciones de venta son transaccionales. El JavaScript mejora la experiencia, pero no sustituye la validación del servidor.

## 5. Resto de la rúbrica

- Criterio 1 (1.5): Bootstrap 5, grillas responsivas, navbar, cards, formularios, tablas adaptables, alertas y badges. Se conservó el diseño del avance y se añadió navegación por rol.
- Criterio 2 (2): Spring Web MVC y REST, `@GetMapping`, `@PostMapping`, redirecciones, respuestas HTTP y controladores separados. La ruta `/` abre el inicio.
- Criterio 3 (2): Thymeleaf y modelo MVC, fragmentos, `th:each`, `th:if`, `th:text`, `th:field`, `th:errors`; catálogo y destacados reales, historial del cliente y consultas del administrador.
- Criterio 4 (2): ORM/JPA. Relaciones Rol 1:N Usuario, Categoría 1:N Producto, Usuario 1:N Boleta, Boleta 1:N DetalleBoleta y Producto 1:N DetalleBoleta. Nueva entidad Consulta independiente (el formulario es público). Claves foráneas, transacciones y repositorios Spring Data.
- Criterio 5 (1.5): Validaciones descritas arriba.
- Criterio 6 (5): Matriz de permisos y autorización por rutas y métodos descritas arriba.
- Criterio 7 (6): La sustentación debe realizarla el grupo. Ver sección siguiente. La nota depende de la evaluación y las pruebas reales; no se garantiza un puntaje.

## 6. Demostración y pruebas manuales

Ejecutar con MySQL antes de exponer. Los resultados de la columna derecha son **esperados, no pruebas ejecutadas en este entorno**.

| Caso | Resultado esperado |
|---|---|
| Registro con correo inválido, nombre con números o contraseñas diferentes | Mensaje de validación; no crea usuario |
| Repetir correo | 409, correo ya registrado |
| Registro válido | Cliente creado y hash en BD, sin contraseña en claro |
| Login incorrecto | 401, sin sesión autenticada nueva |
| Cliente entra a `/panel_roles` o `/api/ventas` | 403 |
| Visitante entra a `/pago` | Redirección a Cuenta |
| Vendedor entra a gestión y guarda un producto válido | Producto persistido |
| Producto con precio negativo o stock negativo | Error de campo; no guarda |
| Vendedor intenta POST eliminar con token válido | 403 |
| Admin elimina producto sin ventas | Se elimina; si tiene ventas se indica desactivar |
| Compra con cantidad superior al stock | Error; no registra venta ni descuenta stock |
| Compra válida | Se crea boleta, detalle y se descuenta stock |
| Cliente consulta `/mis-compras` | Solo sus propias boletas |
| Venta asistida a correo inexistente o de un vendedor | Rechazada |
| Contacto inválido / válido | Rechazado / almacenado en tabla consulta |
| Vendedor abre `/admin/consultas` | 403 |
| Admin abre `/admin/consultas` | Visualiza consultas guardadas |
| POST a `/api/compras` sin token CSRF con sesión válida de cliente | 403 |
| Cerrar sesión y volver a abrir una ruta protegida | Acceso denegado o redirección |

Para demostrar que el servidor valida aunque se omita HTML, iniciar sesión como cliente, abrir F12 → Consola y ejecutar:

```javascript
await TechZoneApi.solicitar('/api/compras', {
  method: 'POST', body: { productos: [{ idProducto: 1, cantidad: 0 }] }
}).catch(error => console.log(error.message));
```

Para mostrar el rol, desde una sesión de CLIENTE, ejecutar:

```javascript
await TechZoneApi.solicitar('/api/ventas').catch(error => console.log(error.message));
```

En Network se debe observar HTTP 400 en el primer caso y 403 en el segundo. No hace falta modificar la base ni borrar datos para estas dos pruebas.

## 7. Guion de sustentación (tres integrantes)

**Integrante 1 — interfaz y arquitectura:** «TechZone es una tienda tecnológica. Utilizamos Bootstrap para la interfaz adaptable, Spring Web para los controladores y Thymeleaf para conectar las vistas con los datos. Los productos provienen de MySQL mediante JPA. La compra se guarda en una boleta y sus detalles. Voy a mostrar Inicio y el catálogo».

**Integrante 2 — validaciones:** «Las validaciones no están únicamente en JavaScript. Spring usa `@Valid` y anotaciones para comprobar los datos del servidor. `BindingResult` muestra los errores en la gestión de productos y el manejador de API devuelve mensajes entendibles. Voy a ingresar un precio negativo y enviar una cantidad inválida desde la consola; ninguno debe guardarse. El servicio verifica stock y precios reales dentro de una transacción».

**Integrante 3 — autorización:** «Existen CLIENTE, VENDEDOR y ADMINISTRADOR. El cliente compra y consulta sus pedidos; el vendedor gestiona productos y registra ventas; el administrador puede además eliminar productos sin ventas y consultar mensajes. Los permisos se verifican con SecurityFilterChain y @PreAuthorize, usando las autoridades ROLE_ cargadas desde MySQL, no solamente ocultando botones. Voy a intentar abrir el panel como cliente, eliminar como vendedor y acceder como administrador. Al cerrar sesión se invalida la sesión del servidor».

Pregunta probable: ¿qué diferencia existe entre autenticación y autorización? Autenticación confirma la identidad mediante correo y contraseña; autorización determina a qué funciones puede acceder esa identidad según su rol.

## 8. Alcance y verificación

- Se conserva la versión Java/Spring, el esquema original y el flujo de compra de demostración. No se integró una pasarela real de pago ni envío real de correos. El contacto se guarda en MySQL.
- No se atribuye cada venta al vendedor en la base original: el panel muestra el registro de boleta, no un vendedor ficticio. La gestión de roles privilegiados se hace mediante SQL por el administrador de la BD.
- Revisión realizada: análisis sintáctico de Java con el parser de JDK 21; `node --check` en todos los JS; comprobación de IDs duplicados de las plantillas. Se agregaron pruebas unitarias y MockMvc de la cadena de Spring Security, pero no se ejecutaron: no hay Maven instalado y la descarga del wrapper no fue posible. Tampoco se inició MySQL ni se verificó en navegador la ejecución de Spring/Thymeleaf. Correr `mvnw.cmd test` y las pruebas manuales antes de la entrega.
