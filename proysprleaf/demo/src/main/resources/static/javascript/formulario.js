document.addEventListener('DOMContentLoaded', () => {
  const formulario = document.getElementById('formConsulta');
  if (!formulario) return;
  const aviso = document.getElementById('mensajeConsulta');
  const consulta = document.getElementById('consulta');
  const contador = document.getElementById('contadorConsulta');
  const contar = () => { if (contador) contador.textContent = String(consulta.value.length); };
  consulta.addEventListener('input', contar); contar();
  formulario.addEventListener('submit', async (event) => {
    event.preventDefault(); formulario.classList.add('was-validated'); aviso.classList.add('d-none');
    if (!formulario.checkValidity()) { formulario.querySelector(':invalid')?.focus(); return; }
    const datos = Object.fromEntries([...new FormData(formulario)].map(([k,v])=>[k,v.trim()]));
    const boton = formulario.querySelector('button[type=submit]'); boton.disabled = true;
    try {
      const respuesta = await TechZoneApi.solicitar('/api/contacto', {method:'POST',body:datos});
      aviso.className = 'alert alert-success'; aviso.textContent = respuesta.mensaje;
      formulario.reset(); formulario.classList.remove('was-validated');
      formulario.querySelectorAll('.is-valid, .is-invalid').forEach(c=>c.classList.remove('is-valid','is-invalid'));
      contar();
    } catch (error) {
      aviso.className = 'alert alert-danger'; aviso.textContent = error.message;
    } finally { boton.disabled = false; aviso.scrollIntoView({behavior:'smooth',block:'nearest'}); }
  });
});
