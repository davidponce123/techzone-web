// Se ejecuta al escribir, pegar o autocompletar. No reemplaza validaciones de Spring Boot.
document.addEventListener('DOMContentLoaded', () => {
  const formatoNombres = /^[\p{L}\p{M}]+(?:[ '\-][\p{L}\p{M}]+)*$/u;
  const caracteresPermitidos = /[^\p{L}\p{M} '\-]/gu;
  const formularios = ['formConsulta', 'formRegistro', 'formLogin'];

  document.querySelectorAll('input[data-solo-letras]').forEach(campo => {
    // Evita pulsaciones no permitidas antes de que aparezcan en la caja.
    campo.addEventListener('beforeinput', evento => {
      if (evento.isComposing || !evento.data || evento.inputType.startsWith('delete')
          || evento.inputType === 'insertFromPaste' || evento.inputType === 'insertFromDrop') return;
      if (caracteresPermitidos.test(evento.data)) evento.preventDefault();
      caracteresPermitidos.lastIndex = 0;
    });
    campo.addEventListener('input', () => {
      const original = campo.value;
      const inicio = campo.selectionStart ?? original.length;
      const prefijo = original.substring(0, inicio);
      const limpio = original.replace(caracteresPermitidos, '').substring(0, Number(campo.maxLength) || 100);
      if (limpio !== original) {
        campo.value = limpio;
        const nuevaPosicion = prefijo.replace(caracteresPermitidos, '').length;
        campo.setSelectionRange(nuevaPosicion, nuevaPosicion);
      }
      const texto = campo.value.trim();
      const minimo = campo.minLength > 0 ? campo.minLength : 2;
      campo.setCustomValidity(
        (texto || !campo.required) && (!texto || (texto.length >= minimo && formatoNombres.test(texto)))
          ? '' : 'Escribe un nombre o apellido válido usando solo letras.'
      );
    });
  });

  formularios.forEach(id => {
    const form = document.getElementById(id);
    if (!form) return;
    form.querySelectorAll('input:not([type=hidden]), textarea, select').forEach(campo => {
      if (campo.type === 'checkbox') return;
      const reflejar = () => {
        if (campo.type === 'password' && campo.id === 'registroConfirmar') {
          const clave = document.getElementById('registroPassword');
          if (clave && campo.value && campo.value !== clave.value) {
            campo.setCustomValidity('Las contraseñas no coinciden.');
          } else campo.setCustomValidity('');
        }
        campo.classList.toggle('is-valid', Boolean(campo.value) && campo.checkValidity());
        campo.classList.toggle('is-invalid', Boolean(campo.value) && !campo.checkValidity());
      };
      campo.addEventListener('input', reflejar);
      campo.addEventListener('change', reflejar);
    });
    const clave = form.querySelector('#registroPassword');
    if (clave) clave.addEventListener('input', () => {
      form.querySelector('#registroConfirmar')?.dispatchEvent(new Event('input'));
    });
  });
});
