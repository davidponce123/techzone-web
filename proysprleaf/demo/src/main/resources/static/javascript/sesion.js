(function () {
  const CLAVE_SESION = "techzoneSesion";

  function guardarSesion(usuario) {
    if (usuario) sessionStorage.setItem(CLAVE_SESION, JSON.stringify(usuario));
    else sessionStorage.removeItem(CLAVE_SESION);
  }

  async function consultarSesion() {
    try {
      const response = await fetch("/api/auth/sesion", {
        credentials: "same-origin",
        headers: { "Accept": "application/json" }
      });
      if (!response.ok) return null;
      const data = await response.json();
      if (data.autenticado && data.usuario) {
        guardarSesion(data.usuario);
        return data.usuario;
      }
      guardarSesion(null);
      return null;
    } catch (_) {
      // Si el servidor no responde, no se concede acceso a partir de datos locales antiguos.
      guardarSesion(null);
      return null;
    }
  }

  async function cerrarSesion() {
    try {
      await TechZoneApi.solicitar('/api/auth/logout', { method: 'POST' });
      guardarSesion(null);
      window.location.href = "/index";
    } catch (error) {
      alert('No se pudo confirmar el cierre de sesión. Recarga la página e inténtalo de nuevo.');
    }
  }

  window.TechZoneSesion = {
    obtenerSesion: () => {
      try { return JSON.parse(sessionStorage.getItem(CLAVE_SESION) || "null"); }
      catch (_) { return null; }
    },
    consultarSesion,
    cerrarSesion
  };

  document.addEventListener("DOMContentLoaded", async function () {
    const sesion = await consultarSesion();
    const estado = document.getElementById("estadoCuenta");
    if (estado && sesion) {
      estado.classList.remove("d-none");
      estado.textContent = `Sesión iniciada como ${sesion.nombre} ${sesion.apellido || ""} (${sesion.correo}).`;
    }

    const botonSalir = document.getElementById("btnCerrarSesion");
    if (botonSalir) {
      botonSalir.addEventListener("click", function () {
        if (confirm("¿Deseas cerrar sesión?")) cerrarSesion();
      });
    }
  });
})();
