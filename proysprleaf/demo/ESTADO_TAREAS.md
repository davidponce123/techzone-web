# Estado del checklist TechZone

**Implementado en el código entregado (requiere compilar y validar con MySQL en un equipo):**

- [x] Usuario, Rol, sus repositorios y JPA (ya existían; se preservaron).
- [x] Registro/login conectados a MySQL (ya existían; integrados con CSRF).
- [x] PBKDF2 sal aleatoria; retiradas las cuentas de prueba por defecto.
- [x] Sesión HTTP y comprobación del rol desde el servidor para páginas y API.
- [x] Boleta/DetalleBoleta con asociaciones a Usuario y Producto.
- [x] Persistencia de boletas y detalles mediante servicio transaccional.
- [x] Validación de productos, precios, stock y descuento atómico.
- [x] Bloqueo pesimista MySQL/InnoDB para prevenir sobreventa.
- [x] Panel conectado a productos y ventas de MySQL (sin datos localStorage ficticios).
- [x] Manejo de producto vendido, categoría inexistente, productos inactivos y carrito desactualizado.
- [x] Uso uniforme de ADMINISTRADOR (se acepta ADMIN solo como compatibilidad para registros antiguos).
- [x] Pruebas unitarias añadidas; guía con casos positivos/negativos.
- [x] Variables de entorno, SQL entregado y diagramas documentados.
- [x] Mensajes de error, autorización 401/403 y páginas 403/404 personalizadas.

**Pendientes o verificaciones en el entorno del equipo:**

- [ ] Ejecutar Maven y los tests (requiere dependencias Maven descargables).
- [ ] Ejecutar MySQL 8, importar SQL, validar mappings JPA y flujo real E2E.
- [ ] Probar compras simultáneas reales con dos usuarios y consultas SQL.
- [ ] Obtener capturas reales de MySQL y CRUD para la exposición.
- [ ] Incorporar pasarela de pago real, seguimiento de vendedor y cambios de estado, **solo si la rúbrica exige estas extensiones**.

## Revisión de formularios, roles y cantidad (octubre de 2026)

- [x] Evitar redimensionar el textarea, añadir longitudes máximas y contador en Contacto.
- [x] Validación en tiempo real y bloqueo de números en nombres/apellidos, incluso al pegar.
- [x] Separar apellidos en Contacto: primero y segundo (opcional), con etiquetas neutrales también en Cuenta.
- [x] Ocultar Eliminar para VENDEDOR y prohibir su endpoint con autorización real (HTTP 403).
- [x] Cantidad de venta ajustada inmediatamente al stock; persistencia protegida por validación transaccional de MySQL.
- [x] Pruebas unitarias añadidas para permiso de eliminación por rol (todavía sin ejecutar aquí).
