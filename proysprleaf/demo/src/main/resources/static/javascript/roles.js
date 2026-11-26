// Administración y vendedor consultan el catálogo y las boletas en MySQL.
(function(){
  const el=id=>document.getElementById(id);
  const esc=t=>String(t??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;');
  const dinero=n=>`S/ ${Number(n).toLocaleString('es-PE',{minimumFractionDigits:2,maximumFractionDigits:2})}`;
  let productos=[];
  async function datos(){
    const sesion=await TechZoneApi.sesion();
    if(!sesion.autenticado || !['ADMINISTRADOR','VENDEDOR'].includes(sesion.usuario.rol)){
      location.href='/Cuenta';return null;
    }
    return sesion.usuario;
  }
  function tablaVentas(id, ventas, admin){
    const body=el(id);if(!body)return;
    body.innerHTML=ventas.length?ventas.map(v=>`<tr><td>${v.id}</td><td>${esc(v.cliente)}<br><small>${esc(v.correoCliente)}</small></td>
      ${admin?'<td>Venta registrada</td>':''}<td>${v.productos.map(p=>`${esc(p.nombre)} × ${p.cantidad}`).join('<br>')}</td>
      <td>${dinero(v.total)}</td><td>${esc(v.estado)}</td></tr>`).join('')
      :`<tr><td colspan="${admin?6:5}" class="text-secondary text-center">Todavía no hay ventas registradas en MySQL.</td></tr>`;
  }
  async function cargarVentas(){
    const ventas=await TechZoneApi.solicitar('/api/ventas');
    tablaVentas('tablaVentasAdmin',ventas,true);
    tablaVentas('tablaVentasVendedor',ventas,false);
  }
  async function cargarProductos(){
    productos=await TechZoneApi.solicitar('/api/productos');
    const lista=el('listaProductosAdmin');
    if(lista)lista.innerHTML=productos.map(p=>`<div class="list-group-item d-flex justify-content-between align-items-center">
      <span>${esc(p.nombre)} — ${dinero(p.precio)} (stock ${p.stock})</span>
      <a class="btn btn-sm btn-outline-primary" href="/vendedor/gestion_productos/editar/${p.idProducto}">Editar</a>
      </div>`).join('')||'<div class="text-secondary">No hay productos activos.</div>';
    const combo=el('ventaProducto');
    if(combo)combo.innerHTML=productos.filter(p=>p.stock>0).map(p=>
      `<option value="${p.idProducto}" data-stock="${p.stock}">${esc(p.nombre)} — ${dinero(p.precio)} (stock ${p.stock})</option>`).join('');
    configurarLimiteVenta();
  }
  function configurarLimiteVenta(){
    const selector=el('ventaProducto'), cantidad=el('ventaCantidad');
    if(!selector || !cantidad)return;
    const avisoStock=el('ventaStockDisponible'), error=el('errorVentaCantidad');
    const ajustar=()=>{
      const producto=productos.find(p=>p.idProducto===Number(selector.value));
      const disponible=producto?Math.min(1000,Math.max(0,Number(producto.stock))):0;
      cantidad.max=String(disponible);
      cantidad.disabled=disponible<1;
      if(avisoStock) avisoStock.textContent=disponible>0?`Disponibles: ${disponible} unidades.`:'No hay stock disponible.';
      if(!cantidad.value || !Number.isFinite(Number(cantidad.value))) cantidad.value=disponible>0?'1':'';
      if(disponible>0 && Number(cantidad.value)>disponible) cantidad.value=String(disponible);
      if(disponible>0 && Number(cantidad.value)<1) cantidad.value='1';
      if(error) error.textContent='';
      const boton=el('formVentaVendedor')?.querySelector('button[type=submit]');
      if(boton) boton.disabled=disponible<1;
    };
    if(!selector.dataset.limiteAsignado){
      selector.addEventListener('change',()=>{cantidad.value='1';ajustar();});
      cantidad.addEventListener('keydown',event=>{
        if(['e','E','+','-','.',','].includes(event.key))event.preventDefault();
      });
      cantidad.addEventListener('input',()=>{
        // Incluso si se pega un número mayor que el stock, se corrige inmediatamente.
        const max=Number(cantidad.max);
        if(cantidad.value==='' || !Number.isFinite(Number(cantidad.value)))return;
        if(Number(cantidad.value)>max){cantidad.value=String(max);if(error)error.textContent='No puedes vender más unidades que el stock.';}
        else if(Number(cantidad.value)<1){cantidad.value='1';if(error)error.textContent='La cantidad mínima es 1.';}
        else if(!Number.isInteger(Number(cantidad.value))){cantidad.value=String(Math.max(1,Math.floor(Number(cantidad.value))));}
        else if(error)error.textContent='';
      });
      cantidad.addEventListener('blur',ajustar);
      selector.dataset.limiteAsignado='true';
    }
    ajustar();
  }
  async function init(){
    const panel=el('panelRoles');if(!panel)return;
    try{
      const sesion=await datos();if(!sesion)return;
      el('rolNombre').textContent=`Bienvenido ${sesion.nombre} ${sesion.apellido||''}`;
      el('rolTipo').textContent=sesion.rol;
      const admin=sesion.rol==='ADMINISTRADOR';
      if(el('seccionAdmin')) el('seccionAdmin').classList.toggle('d-none',!admin);
      el('ventaVendedor').value=`${sesion.nombre} ${sesion.apellido||''}`.trim();
      await Promise.all([cargarProductos(),cargarVentas()]);
      const form=el('formVentaVendedor');
      if(form)form.addEventListener('submit',async e=>{
        e.preventDefault();
        const correo=el('ventaCliente').value.trim();
        const id=Number(el('ventaProducto').value),cantidad=Number(el('ventaCantidad').value);
        const item=productos.find(p=>p.idProducto===id);
        if(!form.checkValidity() || !correo || !Number.isInteger(cantidad) || cantidad<1 || !id){
          el('errorVentaCliente').textContent='Revisa el correo y la cantidad.';return;
        }
        if(!item || cantidad>item.stock){
          configurarLimiteVenta();
          el('errorVentaCantidad').textContent='No puedes registrar una cantidad mayor que el stock disponible.';
          return;
        }
        const btn=form.querySelector('button[type=submit]');btn.disabled=true;
        try{
          const pedido=await TechZoneApi.solicitar('/api/ventas',{method:'POST',body:{correoCliente:correo,
            productos:[{idProducto:id,cantidad}]}});
          el('errorVentaCliente').textContent='';
          el('mensajeVenta').className='alert alert-success';
          el('mensajeVenta').textContent=`Boleta N.º ${pedido.id} guardada en MySQL. Total ${dinero(pedido.total)}.`;
          form.reset();el('ventaVendedor').value=`${sesion.nombre} ${sesion.apellido||''}`.trim();
          await Promise.all([cargarProductos(),cargarVentas()]);
        }catch(error){
          el('mensajeVenta').className='alert alert-danger';el('mensajeVenta').textContent=error.message;
        }finally{configurarLimiteVenta();}
      });
    }catch(error){
      const alerta=document.createElement('div');alerta.className='alert alert-danger';alerta.textContent=error.message;panel.prepend(alerta);
    }
  }
  document.addEventListener('DOMContentLoaded',init);
})();
