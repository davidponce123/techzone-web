# TechZone — cambios de revisión (octubre de 2026)

Este paquete parte de `TechZone_SpringBoot_MySQL_Integrado.zip` y mantiene sus tablas y operaciones existentes.

## Aplicado

1. **Campos que no se extienden**: límite de longitud en nombres, apellidos, correo, asunto y consulta. El área de consulta se mantiene dentro de la tarjeta, tiene `resize: none`, desplazamiento vertical interno y contador 0/500.
2. **Validación inmediata**: `static/javascript/validacion_campos.js` impide teclear dígitos en los nombres y apellidos de **Cuenta** y **Contacto**, los elimina si se pegan, y marca campos válidos/invalidos mientras se escribe. El servidor sigue validando los campos del registro de usuarios; JavaScript por sí solo no es una medida de seguridad.
3. **Apellidos sin etiquetas de parentesco**: la vista de Contacto separa “Primer apellido” y “Segundo apellido (opcional)”. Los mismos rótulos se muestran en Cuenta. Los campos internos `apellidoPaterno` y `apellidoMaterno` permanecen en Java/SQL para compatibilidad con la base existente.
4. **Eliminar solo ADMINISTRADOR**: el botón Eliminar se muestra únicamente a ADMINISTRADOR y el `RoleAuthorizationInterceptor` rechaza con HTTP 403 cualquier petición directa de VENDEDOR hacia `/vendedor/gestion_productos/eliminar/{id}`. Se incluyen dos pruebas de autorización.
5. **Cantidad de venta**: el formulario del VENDEDOR muestra existencias, limita `max` al stock seleccionado, impide entradas fuera de rango durante la escritura y valida nuevamente al confirmar. El servicio de ventas sigue comprobando el stock real en la transacción de MySQL para evitar sobreventas por concurrencia.

## Comprobaciones manuales en el navegador

- Cuenta: escribir `Maria123` en Nombres; solo quedan letras. Probar pegar `Pérez123` en apellidos. Ver el borde cambiar durante la entrada y enviar incompleto.
- Contacto: completar los dos apellidos de forma independiente, hacer una consulta de 500 caracteres, intentar agregar más y arrastrar la esquina de la caja (no debe poderse redimensionar).
- VENDEDOR: entrar en Gestión de productos y comprobar que no existe el botón Eliminar. Intentar enviar un POST directo como vendedor y confirmar HTTP 403. Usar sesión ADMINISTRADOR para confirmar que se permite (respetando los controles de integridad existentes).
- VENDEDOR: seleccionar producto con stock 2, escribir cantidad 10: se ajusta a 2. Realizar una venta y comprobar el descuento en MySQL. Si cambia el stock simultáneamente, prevalece la verificación del servidor.

## Aclaración sobre Contacto

El formulario de Contacto del proyecto recibido solamente valida en el navegador; **no envía correos ni persiste consultas**. El texto mostrado al usuario ahora deja clara esta limitación. Implementar recepción en MySQL/servicio de correos sería una mejora independiente.

## Validación ejecutable

Desde `proysprleaf/demo`: `mvnw.cmd test` en Windows o `./mvnw test` en otros sistemas, una vez disponible Maven y dependencias. Para probar todo el flujo se necesita MySQL con el script SQL adjunto y variables de entorno configuradas según la guía principal.
