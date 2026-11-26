document.addEventListener("DOMContentLoaded", () => {
  const formLogin = document.getElementById("formLogin");
  const formRegistro = document.getElementById("formRegistro");
  const mensaje = document.getElementById("mensajeCuenta");
  if (!formLogin || !formRegistro) return;

  const CLAVE_SESION = "techzoneSesion";
  const mostrarMensaje = (texto, tipo) => {
    if (!mensaje) return;
    mensaje.textContent = texto;
    mensaje.className = `alert alert-${tipo}`;
    mensaje.scrollIntoView({ behavior: "smooth", block: "nearest" });
  };
  const normalizar = (texto) => String(texto || "").trim().toLowerCase();
  const leerRespuesta = async (respuesta) => {
    let datos;
    try { datos = await respuesta.json(); }
    catch (_) { throw new Error("El servidor devolvió una respuesta inválida. Revisa la aplicación Spring Boot."); }
    if (!respuesta.ok || datos.ok === false) throw new Error(datos.mensaje || "No se pudo completar la operación.");
    return datos;
  };

  document.querySelectorAll(".mostrar-clave").forEach((boton) => {
    boton.addEventListener("click", () => {
      const input = document.getElementById(boton.dataset.target);
      if (!input) return;
      const visible = input.type === "text";
      input.type = visible ? "password" : "text";
      const icono = boton.querySelector("i");
      if (icono) icono.className = visible ? "bi bi-eye" : "bi bi-eye-slash";
    });
  });

  const actualizarConfirmacion = () => {
    const password = document.getElementById("registroPassword");
    const confirmar = document.getElementById("registroConfirmar");
    confirmar.setCustomValidity(confirmar.value && confirmar.value !== password.value
      ? "Las contraseñas no coinciden." : "");
  };
  document.getElementById("registroPassword").addEventListener("input", actualizarConfirmacion);
  document.getElementById("registroConfirmar").addEventListener("input", actualizarConfirmacion);

  formRegistro.addEventListener("submit", async (event) => {
    event.preventDefault();
    actualizarConfirmacion();
    if (!formRegistro.checkValidity()) {
      formRegistro.classList.add("was-validated");
      mostrarMensaje("Revisa los campos indicados antes de crear tu cuenta.", "warning");
      return;
    }

    const payload = {
      nombres: document.getElementById("registroNombre").value.trim(),
      apellidoPaterno: document.getElementById("registroApellidoPaterno").value.trim(),
      apellidoMaterno: document.getElementById("registroApellidoMaterno").value.trim(),
      correo: normalizar(document.getElementById("registroCorreo").value),
      contrasena: document.getElementById("registroPassword").value,
      confirmarContrasena: document.getElementById("registroConfirmar").value,
      aceptaTerminos: document.getElementById("terminos").checked
    };
    const boton = formRegistro.querySelector('button[type="submit"]');
    if (boton) boton.disabled = true;
    try {
      const datos = await TechZoneApi.solicitar('/api/auth/registro', { method: 'POST', body: payload });
      formRegistro.reset();
      formRegistro.classList.remove("was-validated");
      document.getElementById("loginCorreo").value = payload.correo;
      document.getElementById("loginPassword").focus();
      bootstrap.Tab.getOrCreateInstance(document.getElementById("login-tab")).show();
      mostrarMensaje(datos.mensaje || "Cuenta creada correctamente. Ahora inicia sesión.", "success");
    } catch (error) {
      mostrarMensaje(error.message || "No se pudo guardar la cuenta en MySQL.", "danger");
    } finally {
      if (boton) boton.disabled = false;
    }
  });

  formLogin.addEventListener("submit", async (event) => {
    event.preventDefault();
    const correoInput = document.getElementById("loginCorreo");
    const passwordInput = document.getElementById("loginPassword");
    const correo = normalizar(correoInput.value);
    const contrasena = passwordInput.value;
    if (!correoInput.checkValidity() || !contrasena) {
      formLogin.classList.add("was-validated");
      mostrarMensaje("Completa correctamente el correo y la contraseña.", "warning");
      return;
    }

    const boton = formLogin.querySelector('button[type="submit"]');
    if (boton) boton.disabled = true;
    try {
      const datos = await TechZoneApi.solicitar('/api/auth/login', {
        method: 'POST', body: { correo, contrasena }
      });
      sessionStorage.setItem(CLAVE_SESION, JSON.stringify(datos.usuario));
      mostrarMensaje(datos.mensaje || `¡Bienvenido, ${datos.usuario.nombre}!`, "success");
      formLogin.classList.remove("was-validated");
      window.location.href = ["ADMINISTRADOR", "VENDEDOR"].includes(datos.usuario.rol) ? "/panel_roles" : "/index";
    } catch (error) {
      passwordInput.value = "";
      mostrarMensaje(error.message || "No se pudo iniciar sesión.", "danger");
    } finally {
      if (boton) boton.disabled = false;
    }
  });

  fetch("/api/auth/sesion", { credentials: "same-origin", headers: { "Accept": "application/json" } })
    .then(r => r.json())
    .then(datos => {
      if (datos.autenticado && datos.usuario) {
        sessionStorage.setItem(CLAVE_SESION, JSON.stringify(datos.usuario));
        mostrarMensaje(`Ya tienes una sesión iniciada como ${datos.usuario.nombre} (${datos.usuario.rol}).`, "info");
      }
    })
    .catch(() => { /* La pantalla de cuenta sigue disponible si el servidor no responde. */ });
});
