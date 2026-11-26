// Único cliente HTTP: todas las acciones que cambian datos llevan CSRF de la sesión.
window.TechZoneApi = (() => {
  async function sesion() {
    const response = await fetch('/api/auth/sesion', { credentials: 'same-origin', cache: 'no-store' });
    if (!response.ok) throw new Error('No se pudo validar tu sesión.');
    return response.json();
  }
  async function solicitar(url, { method = 'GET', body } = {}) {
    const headers = { 'Accept': 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (!['GET', 'HEAD'].includes(method)) {
      const datos = await sesion();
      if (!datos.csrfToken) throw new Error('Sesión caducada. Recarga la página e inténtalo de nuevo.');
      headers['X-CSRF-TOKEN'] = datos.csrfToken;
    }
    let response;
    try {
      response = await fetch(url, {
        method, credentials: 'same-origin', cache: 'no-store', headers,
        ...(body === undefined ? {} : {body: JSON.stringify(body)})
      });
    } catch (_) { throw new Error('No hay conexión con el servidor.'); }
    const content = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(content.mensaje || `Error ${response.status}.`);
    return content;
  }
  return { sesion, solicitar };
})();
