# TechZone — Proyecto final con Spring Security

1. Abre `demo/GUIA_PROYECTO_FINAL.md` para los permisos, validaciones, componentes y sustentación.
2. Si ya tienes la BD del avance 3, haz una copia y ejecuta `demo/database/migracion_final.sql` (crea consulta si falta). Si ya aplicaste esa migración en la versión final, no necesitas cambios adicionales de BD para Spring Security. No ejecutes el SQL completo sobre una base con datos que quieras conservar.
3. Abre `demo` en VS Code. Recupera tu configuración MySQL local del proyecto anterior o usa DB_USER y DB_PASSWORD en PowerShell. No compartas tu clave. Ejecuta ` .\mvnw.cmd clean spring-boot:run` y abre http://localhost:8080/.
4. Las cuentas existentes con hash PBKDF2$ siguen siendo compatibles; cierra sesión e inicia nuevamente. No hay contraseñas demo predeterminadas.
5. Pruebas: ` .\mvnw.cmd test`. No se pudo descargar Maven en el entorno de edición. Se revisó la sintaxis, no se confirmó compilación, ejecución ni pruebas funcionales.

Los documentos AUTH_AND_NAVBAR_FIX, CAMBIOS_SOLICITADOS_REVISION y ESTADO_TAREAS describen versiones anteriores; la guía actual tiene prioridad.
