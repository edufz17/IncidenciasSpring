"use strict";

const porId = id => document.getElementById(id);
const claveSesion = "incidencias.sesion";

const estados = {
    ABIERTA: { texto: "Abierta", estilo: "abierta" },
    EN_PROCESO: { texto: "En proceso", estilo: "proceso" },
    RESUELTA: { texto: "Resuelta", estilo: "resuelta" }
};
const roles = { USER: "Usuario", TECNICO: "Técnico", ADMIN: "Administrador" };
const vistas = {
    mias: ["Mis incidencias", "Consulta el estado de los avisos que has registrado."],
    todas: ["Todas las incidencias", "Consulta y actualiza las incidencias del centro."],
    usuarios: ["Usuarios", "Consulta las cuentas y administra sus roles."]
};

let sesion = recuperarSesion();
let registrando = false;
let vista = "mias";
let revisionVista = 0;
let incidencias = [];
let detalle = null;

function recuperarSesion() {
    try {
        const guardada = JSON.parse(sessionStorage.getItem(claveSesion));
        return guardada ? leerSesion(guardada.token, guardada.nombre) : null;
    } catch {
        sessionStorage.removeItem(claveSesion);
        return null;
    }
}

function leerSesion(token, nombre) {
    const contenido = token.split(".")[1];
    const base64 = contenido.replace(/-/g, "+").replace(/_/g, "/");
    const bytes = Uint8Array.from(atob(base64), letra => letra.charCodeAt(0));
    const { sub, roles: autoridades, exp } = JSON.parse(new TextDecoder().decode(bytes));
    if (typeof nombre !== "string" || typeof sub !== "string" || !Array.isArray(autoridades)
            || !Number.isFinite(exp) || Date.now() >= exp * 1000) {
        throw new Error("La sesión no está disponible. Vuelve a iniciar sesión.");
    }

    // Estos datos solo controlan la vista. Spring valida el JWT y aplica los permisos.
    return {
        token, nombre, id: sub,
        admin: autoridades.includes("ROLE_ADMIN"),
        tecnico: autoridades.includes("ROLE_TECNICO")
    };
}

function mostrarAviso(elemento, mensaje, error = false) {
    elemento.textContent = mensaje;
    elemento.classList.toggle("error", error);
    elemento.hidden = !mensaje;
}

async function api(ruta, { metodo = "GET", datos, publica = false } = {}) {
    const actual = sesion;
    const headers = { Accept: "application/json" };
    if (datos !== undefined) headers["Content-Type"] = "application/json";
    if (!publica && actual) headers.Authorization = "Bearer " + actual.token;

    let respuesta;
    try {
        respuesta = await fetch(ruta, {
            method: metodo,
            headers,
            cache: "no-store",
            body: datos === undefined ? undefined : JSON.stringify(datos)
        });
    } catch {
        throw new Error("No se ha podido conectar con la API. Inténtalo de nuevo.");
    }

    const esJson = respuesta.headers.get("content-type")?.includes("json");
    const cuerpo = esJson && respuesta.status !== 204 ? await respuesta.json() : null;
    if (!respuesta.ok) {
        if (respuesta.status === 401 && !publica && sesion === actual) {
            cerrarSesion("La sesión ha terminado. Vuelve a iniciar sesión.");
        }
        const mensaje = {
            400: "Revisa los datos enviados.",
            401: publica ? "El nombre de usuario o la contraseña son incorrectos." : "La sesión ha terminado.",
            403: "Tu cuenta no tiene permiso para realizar esta operación.",
            404: "No se ha encontrado el recurso solicitado.",
            409: "Los datos entran en conflicto con un registro existente."
        }[respuesta.status];
        throw new Error(cuerpo?.error || mensaje || "La API devolvió un error (" + respuesta.status + ").");
    }

    return cuerpo;
}

function ponerModo(registro) {
    registrando = registro;
    porId("modo-login").setAttribute("aria-pressed", String(!registro));
    porId("modo-registro").setAttribute("aria-pressed", String(registro));
    porId("auth-titulo").textContent = registro ? "Crea tu cuenta" : "Inicia sesión";
    porId("auth-descripcion").textContent = registro
        ? "Regístrate para comunicar una incidencia en el centro."
        : "Accede a tu cuenta para consultar y registrar incidencias.";
    porId("fecha-campo").hidden = !registro;
    porId("fecha").required = registro;
    porId("clave").autocomplete = registro ? "new-password" : "current-password";
    porId("clave").value = "";
    porId("enviar-acceso").textContent = registro ? "Crear cuenta" : "Iniciar sesión";
    mostrarAviso(porId("auth-aviso"), "");
}

function cerrarSesion(aviso = "") {
    sesion = null;
    sessionStorage.removeItem(claveSesion);
    revisionVista++;
    incidencias = [];
    detalle = null;
    porId("incidencias-cuerpo").replaceChildren();
    porId("usuarios-cuerpo").replaceChildren();
    porId("dialog-nueva").close();
    porId("dialog-detalle").close();
    porId("aplicacion").hidden = true;
    porId("acceso").hidden = false;
    porId("salto").href = "#auth-titulo";
    ponerModo(false);
    mostrarAviso(porId("auth-aviso"), aviso, Boolean(aviso));
    porId("nombre").focus();
}

function abrirEspacio() {
    const { nombre, admin, tecnico } = sesion;
    porId("cuenta").textContent = nombre;
    porId("avatar").textContent = Array.from(nombre)[0]?.toLocaleUpperCase("es") || "?";
    porId("cuenta-rol").textContent = admin ? roles.ADMIN : tecnico ? roles.TECNICO : roles.USER;
    porId("nav-todas").hidden = !(admin || tecnico);
    porId("nav-usuarios").hidden = !admin;
    porId("form-estado").hidden = !(admin || tecnico);
    porId("eliminar").hidden = !admin;
    porId("acceso").hidden = true;
    porId("aplicacion").hidden = false;
    porId("salto").href = "#contenido";
    cambiarVista("mias");
}

async function cambiarVista(siguiente) {
    vista = siguiente;
    const usuarios = vista === "usuarios";
    porId("vista-titulo").textContent = vistas[vista][0];
    porId("vista-descripcion").textContent = vistas[vista][1];
    for (const clave of Object.keys(vistas)) {
        const boton = porId("nav-" + clave);
        if (clave === vista) boton.setAttribute("aria-current", "page");
        else boton.removeAttribute("aria-current");
    }
    porId("panel-incidencias").hidden = usuarios;
    porId("panel-usuarios").hidden = !usuarios;
    porId("nueva").hidden = usuarios;
    porId("buscar").value = "";
    porId("estado-filtro").value = "";
    mostrarAviso(porId("aviso"), "");
    await cargarVista();
}

async function cargarVista() {
    const revision = ++revisionVista;
    const usuarios = vista === "usuarios";
    const prefijo = usuarios ? "usuarios" : "incidencias";
    const vacio = porId(prefijo + "-vacio");
    const tabla = porId(prefijo + "-tabla");
    const filtros = [porId("buscar"), porId("estado-filtro")];
    tabla.hidden = true;
    vacio.hidden = false;
    vacio.textContent = usuarios ? "Cargando usuarios…" : "Cargando incidencias…";
    if (!usuarios) {
        incidencias = [];
        for (const filtro of filtros) filtro.disabled = true;
        for (const id of ["total-abiertas", "total-proceso", "total-resueltas"]) porId(id).textContent = "—";
    }

    try {
        const datos = await api(usuarios ? "/usuarios" : "/incidencias");
        if (revision !== revisionVista) return;
        if (usuarios) {
            dibujarUsuarios(datos);
        } else {
            incidencias = (vista === "mias" ? datos.filter(item => item.autorId === sesion.id) : datos)
                .sort((a, b) => b.id - a.id);
            porId("total-abiertas").textContent = contar("ABIERTA");
            porId("total-proceso").textContent = contar("EN_PROCESO");
            porId("total-resueltas").textContent = contar("RESUELTA");
            for (const filtro of filtros) filtro.disabled = false;
            dibujarIncidencias();
        }
    } catch (error) {
        if (revision !== revisionVista) return;
        vacio.textContent = usuarios ? "No se pudo cargar el listado de usuarios." : "No se pudo cargar el listado de incidencias.";
        mostrarAviso(porId("aviso"), error.message, true);
    }
}

function contar(estado) {
    return incidencias.filter(item => item.estadoAveria === estado).length;
}

function etiquetaEstado(estado) {
    const { texto, estilo } = estados[estado] ?? { texto: "Sin estado", estilo: "" };
    const etiqueta = document.createElement("span");
    etiqueta.className = ("badge " + estilo).trim();
    etiqueta.textContent = texto;
    return etiqueta;
}

function fechaVisible(fecha) {
    if (!fecha) return "Sin fecha";
    const valor = new Date(fecha);
    if (Number.isNaN(valor.getTime())) return "Sin fecha";
    return new Intl.DateTimeFormat("es", { dateStyle: "medium" }).format(valor);
}

function dibujarIncidencias() {
    const consulta = porId("buscar").value.trim().toLocaleLowerCase("es");
    const estado = porId("estado-filtro").value;
    const filtradas = incidencias.filter(item =>
        (!estado || item.estadoAveria === estado)
        && (item.titulo.toLocaleLowerCase("es").includes(consulta)
            || ("#" + item.id).includes(consulta)));

    const filas = filtradas.map(item => {
        const fila = document.createElement("tr");
        const celda = fila.insertCell();
        const ver = document.createElement("button");
        ver.type = "button";
        ver.className = "ticket-link";
        ver.textContent = item.titulo;
        ver.addEventListener("click", () => abrirDetalle(item.id, ver));

        const numero = document.createElement("span");
        numero.className = "ticket-number";
        numero.textContent = "#" + item.id;
        celda.append(ver, numero);
        fila.insertCell().append(etiquetaEstado(item.estadoAveria));
        fila.insertCell().textContent = fechaVisible(item.fechaCreacion);
        fila.insertCell().textContent = item.autorNombre || "Sin autor";
        return fila;
    });

    porId("incidencias-cuerpo").replaceChildren(...filas);
    porId("incidencias-tabla").hidden = filas.length === 0;
    const vacio = porId("incidencias-vacio");
    vacio.textContent = incidencias.length === 0
        ? "Todavía no hay incidencias en este listado."
        : "No hay incidencias que coincidan con estos filtros.";
    vacio.hidden = filas.length > 0;
}

function rellenarSelector(selector, opciones, valor) {
    selector.replaceChildren(...Object.entries(opciones).map(([clave, texto]) => new Option(texto, clave)));
    selector.value = valor;
}

function dibujarUsuarios(usuarios) {
    const filas = usuarios.map(usuario => {
        const fila = document.createElement("tr");
        fila.insertCell().textContent = usuario.nombreUsuario;
        const celdaRol = fila.insertCell();

        if (usuario.id === sesion.id) {
            celdaRol.textContent = roles[usuario.rol] || usuario.rol;
            fila.insertCell().textContent = "Tu cuenta";
            return fila;
        }

        const selector = document.createElement("select");
        selector.setAttribute("aria-label", "Rol de " + usuario.nombreUsuario);
        rellenarSelector(selector, roles, usuario.rol);
        celdaRol.append(selector);

        const guardar = document.createElement("button");
        guardar.type = "button";
        guardar.textContent = "Guardar rol";
        guardar.className = "button secondary";
        guardar.setAttribute("aria-label", "Guardar rol de " + usuario.nombreUsuario);
        guardar.addEventListener("click", () => guardarRol(usuario.id, usuario.nombreUsuario, selector, guardar));
        fila.insertCell().append(guardar);
        return fila;
    });
    porId("usuarios-cuerpo").replaceChildren(...filas);
    porId("usuarios-tabla").hidden = filas.length === 0;
    porId("usuarios-vacio").hidden = filas.length > 0;
    porId("usuarios-vacio").textContent = "Todavía no hay usuarios.";
}

async function guardarRol(id, nombre, selector, boton) {
    const revision = revisionVista;
    selector.disabled = true;
    boton.disabled = true;
    mostrarAviso(porId("aviso"), "");
    try {
        await api("/usuarios/" + encodeURIComponent(id) + "/rol?rol=" +
            encodeURIComponent(selector.value), {
            metodo: "PATCH"
        });
        if (revision === revisionVista) mostrarAviso(porId("aviso"), "Rol actualizado para " + nombre + ".");
    } catch (error) {
        if (revision === revisionVista) mostrarAviso(porId("aviso"), error.message, true);
    } finally {
        selector.disabled = false;
        boton.disabled = false;
    }
}

function dibujarDetalle(item) {
    detalle = item;
    porId("detalle-titulo").textContent = item.titulo;
    porId("detalle-estado").replaceChildren(etiquetaEstado(item.estadoAveria));
    porId("detalle-meta").textContent = "#" + item.id + " · " + fechaVisible(item.fechaCreacion)
        + " · " + (item.autorNombre || "Sin autor");
    porId("detalle-descripcion").textContent = item.descripcion || "Sin descripción";
    rellenarSelector(porId("estado-editar"),
        Object.fromEntries(Object.entries(estados).map(([clave, valor]) => [clave, valor.texto])),
        item.estadoAveria);
}

async function abrirDetalle(id, boton) {
    const revision = revisionVista;
    boton.disabled = true;
    mostrarAviso(porId("aviso"), "");
    try {
        const item = await api("/incidencias/" + id);
        if (revision !== revisionVista || porId("dialog-detalle").open || porId("dialog-nueva").open) return;
        dibujarDetalle(item);
        mostrarAviso(porId("detalle-aviso"), "");
        porId("dialog-detalle").showModal();
    } catch (error) {
        if (revision === revisionVista) mostrarAviso(porId("aviso"), error.message, true);
    } finally {
        boton.disabled = false;
    }
}

porId("form-acceso").addEventListener("submit", async evento => {
    evento.preventDefault();
    const campos = Object.fromEntries(new FormData(evento.currentTarget));
    const mensaje = porId("auth-aviso");
    const controles = ["modo-login", "modo-registro", "enviar-acceso"].map(porId);
    for (const control of controles) control.disabled = true;
    mostrarAviso(mensaje, "");

    try {
        const nombreUsuario = campos.nombreUsuario.trim();
        if (!nombreUsuario) throw new Error("Introduce un nombre de usuario.");
        if (new TextEncoder().encode(campos.password).length > 72) {
            throw new Error("La contraseña debe ocupar como máximo 72 bytes.");
        }

        const datos = { nombreUsuario, password: campos.password };
        if (registrando) {
            datos.fechaNacimiento = campos.fechaNacimiento;
            await api("/auth/register", { metodo: "POST", datos, publica: true });
            ponerModo(false);
            mostrarAviso(mensaje, "Cuenta creada. Ya puedes iniciar sesión.");
            porId("clave").focus();
        } else {
            const { token } = await api("/auth/login", { metodo: "POST", datos, publica: true });
            sesion = leerSesion(token, nombreUsuario);
            sessionStorage.setItem(claveSesion, JSON.stringify({ token, nombre: nombreUsuario }));
            porId("clave").value = "";
            abrirEspacio();
            porId("contenido").focus();
        }
    } catch (error) {
        mostrarAviso(mensaje, error.message, true);
    } finally {
        for (const control of controles) control.disabled = false;
    }
});

porId("form-incidencia").addEventListener("submit", async evento => {
    evento.preventDefault();
    const formulario = evento.currentTarget;
    const boton = evento.submitter;
    const datos = Object.fromEntries(new FormData(formulario));
    datos.titulo = datos.titulo.trim();
    datos.descripcion = datos.descripcion.trim();
    const actual = sesion;
    boton.disabled = true;
    mostrarAviso(porId("nueva-aviso"), "");
    try {
        if (!datos.titulo || !datos.descripcion) throw new Error("Introduce un título y una descripción.");
        await api("/incidencias", { metodo: "POST", datos });
        if (sesion !== actual) return;
        porId("dialog-nueva").close();
        formulario.reset();
        mostrarAviso(porId("aviso"), "Incidencia registrada.");
        await cargarVista();
    } catch (error) {
        if (sesion === actual) mostrarAviso(porId("nueva-aviso"), error.message, true);
    } finally {
        boton.disabled = false;
    }
});

porId("form-estado").addEventListener("submit", async evento => {
    evento.preventDefault();
    const boton = evento.submitter;
    const actual = sesion;
    const id = detalle.id;
    boton.disabled = true;
    porId("eliminar").disabled = true;
    mostrarAviso(porId("detalle-aviso"), "");
    try {
        const item = await api("/incidencias/" + id + "/estado", {
            metodo: "PATCH",
            datos: porId("estado-editar").value
        });
        if (sesion !== actual) return;
        if (detalle?.id === id && porId("dialog-detalle").open) {
            dibujarDetalle(item);
            mostrarAviso(porId("detalle-aviso"), "Estado actualizado.");
        }
        await cargarVista();
    } catch (error) {
        if (sesion === actual && detalle?.id === id) mostrarAviso(porId("detalle-aviso"), error.message, true);
    } finally {
        boton.disabled = false;
        porId("eliminar").disabled = false;
    }
});

porId("eliminar").addEventListener("click", async evento => {
    if (!window.confirm("¿Eliminar definitivamente esta incidencia?")) return;
    const boton = evento.currentTarget;
    const actual = sesion;
    const id = detalle.id;
    const guardar = porId("form-estado").querySelector("button");
    boton.disabled = true;
    guardar.disabled = true;
    mostrarAviso(porId("detalle-aviso"), "");
    try {
        await api("/incidencias/" + id, { metodo: "DELETE" });
        if (sesion !== actual) return;
        if (detalle?.id === id) porId("dialog-detalle").close();
        mostrarAviso(porId("aviso"), "Incidencia eliminada.");
        await cargarVista();
    } catch (error) {
        if (sesion === actual && detalle?.id === id) mostrarAviso(porId("detalle-aviso"), error.message, true);
    } finally {
        boton.disabled = false;
        guardar.disabled = false;
    }
});

porId("modo-login").addEventListener("click", () => ponerModo(false));
porId("modo-registro").addEventListener("click", () => ponerModo(true));
porId("salir").addEventListener("click", () => cerrarSesion());
porId("buscar").addEventListener("input", dibujarIncidencias);
porId("estado-filtro").addEventListener("change", dibujarIncidencias);
porId("nueva").addEventListener("click", () => {
    mostrarAviso(porId("nueva-aviso"), "");
    porId("dialog-nueva").showModal();
});

for (const clave of Object.keys(vistas)) {
    porId("nav-" + clave).addEventListener("click", () => cambiarVista(clave));
}
for (const boton of document.querySelectorAll("[data-cerrar]")) {
    boton.addEventListener("click", () => porId(boton.dataset.cerrar).close());
}
if (sesion) abrirEspacio();
