// El carrito local es solo borrador; el servidor verifica precios, estado y stock.
const CLAVE_CARRITO = 'techzoneCarrito';
function obtenerCarrito() {
  try { const a = JSON.parse(localStorage.getItem(CLAVE_CARRITO) || '[]'); return Array.isArray(a) ? a : []; }
  catch (_) { return []; }
}
function guardarCarrito(a) { localStorage.setItem(CLAVE_CARRITO, JSON.stringify(a)); actualizarContador(); }
function actualizarContador() {
  const el = document.getElementById('contadorCarrito');
  if (el) el.textContent = obtenerCarrito().reduce((s,p) => s+(Number(p.cantidad)||0), 0);
}
function dinero(n) { return `S/ ${Number(n).toLocaleString('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`; }
function escapar(v) { return String(v ?? '').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;'); }
function aviso(mensaje, nivel='warning') {
  const el = document.getElementById('mensajeCarrito') || document.getElementById('mensajePago');
  if (!el) { alert(mensaje); return; }
  el.className = `alert alert-${nivel} mt-3`;
  el.textContent = mensaje;
}
async function refrescarCarrito() {
  const anterior = obtenerCarrito();
  if (!anterior.length) return { carrito: [], cambios: [] };
  const datos = await TechZoneApi.solicitar('/api/productos');
  const mapa = new Map(datos.map(p => [Number(p.idProducto),p]));
  const cambios=[]; const carrito=[];
  for (const viejo of anterior) {
    const actual = mapa.get(Number(viejo.idProducto));
    if (!actual || !actual.activo) { cambios.push(`${viejo.nombre}: ya no está disponible y se retiró.`); continue; }
    if (Number(actual.stock) < 1) { cambios.push(`${actual.nombre}: agotado y se retiró.`); continue; }
    const cantidad = Math.max(1,Math.min(Math.floor(Number(viejo.cantidad))||1,actual.stock,1000));
    if (cantidad !== Number(viejo.cantidad)) cambios.push(`${actual.nombre}: cantidad ajustada a ${cantidad}.`);
    if (Number(viejo.precio) !== Number(actual.precio)) cambios.push(`${actual.nombre}: precio actualizado a ${dinero(actual.precio)}.`);
    carrito.push({idProducto:actual.idProducto,nombre:actual.nombre,descripcion:actual.descripcion,
      imagen:actual.imagen,precio:Number(actual.precio),stock:actual.stock,cantidad});
  }
  guardarCarrito(carrito);
  return {carrito,cambios};
}
async function agregarProducto(producto) {
  try {
    const s = await TechZoneApi.sesion();
    if (!s.autenticado) { location.href='/Cuenta'; return; }
    if (s.usuario.rol !== 'CLIENTE') { aviso('Solo los clientes pueden agregar productos al carrito. Usa el panel para registrar ventas.'); return; }
    const p = await TechZoneApi.solicitar(`/api/productos/${producto.idProducto}`);
    if (!p.activo || p.stock < 1) { aviso('Este producto ya no está disponible.'); return; }
    const c=obtenerCarrito(), a=c.find(v => Number(v.idProducto)===p.idProducto);
    if (a) {
      if (a.cantidad >= Math.min(p.stock,1000)) { aviso('No hay suficiente stock.'); return; }
      a.cantidad++;
      a.precio=Number(p.precio); a.stock=p.stock;
    } else c.push({idProducto:p.idProducto,nombre:p.nombre,descripcion:p.descripcion,
      imagen:p.imagen,precio:Number(p.precio),stock:p.stock,cantidad:1});
    guardarCarrito(c); aviso(`${p.nombre} añadido al carrito.`, 'success');
  } catch(e) { aviso(e.message, 'danger'); }
}
function configurarProductos() {
  document.querySelectorAll('.product-card').forEach(card => {
    const producto={idProducto:Number(card.dataset.id),nombre:card.querySelector('.card-title')?.textContent.trim()};
    card.querySelector('.agregar-carrito')?.addEventListener('click',()=>agregarProducto(producto));
    card.querySelector('.ver-detalle')?.addEventListener('click',()=>{
      document.getElementById('modalNombre').textContent=producto.nombre;
      document.getElementById('modalDescripcion').textContent=card.querySelector('.card-text')?.textContent.trim()||'';
      document.getElementById('modalPrecio').textContent=dinero(card.dataset.precio);
      const modal=bootstrap.Modal.getOrCreateInstance(document.getElementById('productoModal'));
      const btn=document.getElementById('modalAgregar');
      btn.disabled=Number(card.dataset.stock)<1;
      btn.onclick=()=>{agregarProducto(producto);modal.hide();};
      modal.show();
    });
  });
}
function renderCarrito() {
  const lista=document.getElementById('listaCarrito'); if (!lista) return;
  const c=obtenerCarrito();
  document.getElementById('carritoVacio').classList.toggle('d-none',c.length>0);
  document.getElementById('carritoContenido').classList.toggle('d-none',c.length===0);
  lista.innerHTML=c.map((p,i)=>`<div class="card shadow-sm"><div class="card-body"><div class="row g-3 align-items-center">
    <div class="col-3 col-md-2"><img src="${escapar(p.imagen || '/imagenes/sin-imagen.webp')}" alt="${escapar(p.nombre)}" class="img-fluid rounded"></div>
    <div class="col-9 col-md-4"><strong>${escapar(p.nombre)}</strong><div class="small text-secondary">Stock: ${escapar(p.stock)}</div></div>
    <div class="col-6 col-md-3"><button class="btn btn-sm btn-outline-secondary cantidad" data-i="${i}" data-d="-1">−</button>
    <span class="mx-2">${escapar(p.cantidad)}</span><button class="btn btn-sm btn-outline-secondary cantidad" data-i="${i}" data-d="1" ${p.cantidad>=Math.min(p.stock,1000)?'disabled':''}>+</button></div>
    <div class="col-4 col-md-2">${dinero(p.precio*p.cantidad)}</div>
    <div class="col-2 col-md-1"><button class="btn btn-sm btn-danger eliminar" data-i="${i}">×</button></div>
  </div></div></div>`).join('');
  const sub=c.reduce((s,p)=>s+p.precio*p.cantidad,0), envio=sub>=300?0:15;
  document.getElementById('subtotal').textContent=dinero(sub);
  document.getElementById('envio').textContent=envio?dinero(envio):'Gratis';
  document.getElementById('total').textContent=dinero(sub+envio);
  lista.querySelectorAll('.cantidad').forEach(b=>b.onclick=()=>{
    const c=obtenerCarrito(), i=Number(b.dataset.i), n=c[i].cantidad+Number(b.dataset.d);
    if (n<=0) c.splice(i,1); else if (n<=Math.min(c[i].stock,1000)) c[i].cantidad=n;
    guardarCarrito(c);renderCarrito();
  });
  lista.querySelectorAll('.eliminar').forEach(b=>b.onclick=()=>{
    const c=obtenerCarrito();c.splice(Number(b.dataset.i),1);guardarCarrito(c);renderCarrito();
  });
  const vaciar=document.getElementById('btnVaciar');
  if (vaciar) vaciar.onclick=()=>{guardarCarrito([]);renderCarrito();};
  const pagar=document.getElementById('btnPagar');
  if (pagar) pagar.onclick=async()=>{
    try {const s=await TechZoneApi.sesion(); if (!s.autenticado){location.href='/Cuenta';return;}
      if(s.usuario.rol!=='CLIENTE'){aviso('Solo el cliente puede confirmar pedidos.');return;}
      const actualizado=await refrescarCarrito();renderCarrito();
      if (actualizado.cambios.length){aviso(actualizado.cambios.join(' '));return;}
      if (actualizado.carrito.length) location.href='/pago';
    }catch(e){aviso(e.message,'danger');}
  };
}
async function configurarPago() {
  const form=document.getElementById('formPago'); if(!form)return;
  try {
    const s=await TechZoneApi.sesion(); if(!s.autenticado){location.href='/Cuenta';return;}
    const actualizado=await refrescarCarrito();
    if(actualizado.cambios.length) aviso(actualizado.cambios.join(' '));
    if(!actualizado.carrito.length){location.href='/productos';return;}
    const c=actualizado.carrito, sub=c.reduce((v,p)=>v+p.precio*p.cantidad,0);
    document.getElementById('pagoNombre').value=s.usuario.nombre||'';
    document.getElementById('pagoApellido').value=s.usuario.apellido||'';
    document.getElementById('pagoCorreo').value=s.usuario.correo||'';
    document.getElementById('totalPago').textContent=dinero(sub+(sub>=300?0:15));
    document.getElementById('resumenPago').innerHTML=c.map(p=>`<div class="d-flex justify-content-between py-2"><span>${escapar(p.nombre)} × ${escapar(p.cantidad)}</span><strong>${dinero(p.precio*p.cantidad)}</strong></div>`).join('');
  }catch(e){aviso(e.message,'danger');}
  form.addEventListener('submit',async e=>{
    e.preventDefault();
    if(!form.checkValidity()){form.classList.add('was-validated');return;}
    const btn=form.querySelector('button[type=submit]');btn.disabled=true;
    try {
      const actualizado=await refrescarCarrito();
      if(actualizado.cambios.length){aviso(`${actualizado.cambios.join(' ')} Revisa los cambios antes de confirmar.`);btn.disabled=false;return;}
      if(!actualizado.carrito.length)throw new Error('El carrito está vacío.');
      const pedido=await TechZoneApi.solicitar('/api/compras',{method:'POST',body:{productos:actualizado.carrito.map(p=>({idProducto:p.idProducto,cantidad:p.cantidad}))}});
      guardarCarrito([]);
      aviso(`Boleta N.º ${pedido.id} registrada en MySQL. Total: ${dinero(pedido.total)}. Pedido de demostración sin cobro real.`,'success');
    }catch(err){aviso(err.message,'danger');btn.disabled=false;}
  });
}
document.addEventListener('DOMContentLoaded',()=>{
  actualizarContador();configurarProductos();renderCarrito();
  if(document.getElementById('listaCarrito'))refrescarCarrito()
    .then(r=>{renderCarrito();if(r.cambios.length)aviso(r.cambios.join(' '));})
    .catch(e=>aviso(e.message,'danger'));
  configurarPago();
});
