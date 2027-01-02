const API = "/api/pratos";
const API_PEDIDOS = "/api/pedidos";
const API_FATURAMENTO = "/api/faturamento";
const API_LOGIN = "/api/login";
const API_EXPORTAR_CSV = "/api/exportar/pratos";

// ================= ELEMENTOS DE LOGIN =================
const telaLogin = document.getElementById("telaLogin");
const appPrincipal = document.getElementById("appPrincipal");
const formLogin = document.getElementById("formLogin");
const loginUsername = document.getElementById("loginUsername");
const loginPassword = document.getElementById("loginPassword");
const loginErro = document.getElementById("loginErro");
const btnLogout = document.getElementById("btnLogout");
const usuarioLogadoSpan = document.getElementById("usuarioLogado");

// ================= ELEMENTOS DE PRATOS =================
const corpoTabela = document.getElementById("corpoTabela");
const form = document.getElementById("formPrato");
const pratoIdInput = document.getElementById("pratoId");
const nomeInput = document.getElementById("nome");
const precoInput = document.getElementById("preco");
const descricaoInput = document.getElementById("descricao");
const btnSalvar = document.getElementById("btnSalvar");
const btnCancelar = document.getElementById("btnCancelar");
const formTitulo = document.getElementById("formTitulo");
const vazioMsg = document.getElementById("vazio");

// ================= ELEMENTOS DE FILTRO =================
const filtroNome = document.getElementById("filtroNome");
const filtroMin = document.getElementById("filtroMin");
const filtroMax = document.getElementById("filtroMax");
const btnFiltrar = document.getElementById("btnFiltrar");
const btnLimparFiltro = document.getElementById("btnLimparFiltro");
const btnExportarCsv = document.getElementById("btnExportarCsv");

// ================= ELEMENTOS DE PEDIDOS =================
const btnNovoPedido = document.getElementById("btnNovoPedido");
const areaPedidoAtivo = document.getElementById("areaPedidoAtivo");
const pedidoNumeroSpan = document.getElementById("pedidoNumero");
const btnPagarPedido = document.getElementById("btnPagarPedido");
const btnFecharPedido = document.getElementById("btnFecharPedido");
const selectPrato = document.getElementById("selectPrato");
const btnAddItem = document.getElementById("btnAddItem");
const listaItensPedido = document.getElementById("listaItensPedido");
const pedidoTotalSpan = document.getElementById("pedidoTotal");
const corpoTabelaPedidos = document.getElementById("corpoTabelaPedidos");
const vazioPedidos = document.getElementById("vazioPedidos");
const faturamentoTotalSpan = document.getElementById("faturamentoTotal");

// ================= ELEMENTOS DE RELATÓRIOS =================
const relInicio = document.getElementById("relInicio");
const relFim = document.getElementById("relFim");
const btnRelFaturamento = document.getElementById("btnRelFaturamento");
const relTotalPeriodo = document.getElementById("relTotalPeriodo");
const corpoMaisVendidos = document.getElementById("corpoMaisVendidos");
const corpoFaturamentoDia = document.getElementById("corpoFaturamentoDia");

// ================= ELEMENTOS DE USUÁRIOS =================
const API_USUARIOS = "/api/usuarios";
const formUsuario = document.getElementById("formUsuario");
const novoUsername = document.getElementById("novoUsername");
const novaSenha = document.getElementById("novaSenha");
const corpoUsuarios = document.getElementById("corpoUsuarios");

let editando = false;
let pedidoAtivo = null;

// ================= AUTENTICAÇÃO / TOKEN =================

function getToken() {
    return localStorage.getItem("token");
}

function setSessao(token, username) {
    localStorage.setItem("token", token);
    localStorage.setItem("username", username);
}

function limparSessao() {
    localStorage.removeItem("token");
    localStorage.removeItem("username");
}

function headersAuth(extra = {}) {
    const token = getToken();
    return {
        ...extra,
        ...(token ? { "Authorization": "Bearer " + token } : {})
    };
}

function mostrarLogin() {
    appPrincipal.classList.add("hidden");
    telaLogin.classList.remove("hidden");
}

function mostrarApp() {
    telaLogin.classList.add("hidden");
    appPrincipal.classList.remove("hidden");
    usuarioLogadoSpan.textContent = localStorage.getItem("username") || "";
    carregarPratos();
    carregarSelectPratos();
    carregarPedidos();
    if (typeof carregarMaisVendidos === "function") carregarMaisVendidos();
    if (typeof carregarFaturamentoPorDia === "function") carregarFaturamentoPorDia();
    if (typeof carregarUsuarios === "function") carregarUsuarios();
}

async function fetchAutenticado(url, options = {}) {
    const resp = await fetch(url, {
        ...options,
        headers: headersAuth(options.headers || {})
    });
    if (resp.status === 401) {
        limparSessao();
        mostrarLogin();
        throw new Error("Sessão expirada. Faça login novamente.");
    }
    return resp;
}

async function extrairErro(resp, padrao) {
    try {
        const data = await resp.json();
        return data.erro || padrao;
    } catch {
        return padrao;
    }
}

formLogin.addEventListener("submit", async (e) => {
    e.preventDefault();
    loginErro.classList.add("hidden");

    const username = loginUsername.value.trim();
    const password = loginPassword.value;

    try {
        const resp = await fetch(API_LOGIN, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ username, password })
        });

        if (!resp.ok) {
            const msg = await extrairErro(resp, "Usuário ou senha inválidos");
            loginErro.textContent = msg;
            loginErro.classList.remove("hidden");
            return;
        }

        const data = await resp.json();
        setSessao(data.token, data.username);
        loginPassword.value = "";
        mostrarApp();
    } catch (err) {
        loginErro.textContent = "Erro ao conectar ao servidor.";
        loginErro.classList.remove("hidden");
    }
});

btnLogout.addEventListener("click", () => {
    limparSessao();
    pedidoAtivo = null;
    areaPedidoAtivo.classList.add("hidden");
    mostrarLogin();
});

btnExportarCsv.addEventListener("click", async (e) => {
    e.preventDefault();
    try {
        const resp = await fetchAutenticado(API_EXPORTAR_CSV);
        if (!resp.ok) {
            const msg = await extrairErro(resp, "Não foi possível exportar o CSV.");
            alert("Erro: " + msg);
            return;
        }
        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "pratos.csv";
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(url);
    } catch (err) {
        alert("Erro: " + err.message);
    }
});

// ================= CRUD DE PRATOS =================

async function carregarPratos() {
    try {
        const nome = filtroNome.value.trim();
        const min = filtroMin.value.trim();
        const max = filtroMax.value.trim();

        if (min && max && Number(min.replace(",", ".")) > Number(max.replace(",", "."))) {
            alert("O preço mínimo não pode ser maior que o máximo.");
            return;
        }

        let url = API;
        const params = new URLSearchParams();
        if (nome) params.append("nome", nome);
        if (min) params.append("min", min);
        if (max) params.append("max", max);

        if (params.toString()) {
            url = `${API}/buscar?${params.toString()}`;
        }

        const resp = await fetchAutenticado(url, { cache: "no-store" });
        if (!resp.ok) {
            const msg = await extrairErro(resp, "Erro na API: " + resp.status);
            throw new Error(msg);
        }

        const texto = await resp.text();
        if (!texto || texto.trim() === "") {
            throw new Error("Resposta vazia da API");
        }

        const pratos = JSON.parse(texto);
        if (!Array.isArray(pratos)) {
            throw new Error("Formato inválido: esperado um array de pratos");
        }

        renderizarTabela(pratos);
    } catch (e) {
        console.error("Erro ao carregar cardápio:", e);
        corpoTabela.innerHTML = `<tr><td colspan="5" class="text-danger">Erro ao carregar cardápio: ${e.message}</td></tr>`;
    }
}

function renderizarTabela(pratos) {
    corpoTabela.innerHTML = "";

    if (!pratos || pratos.length === 0) {
        vazioMsg.classList.remove("hidden");
        return;
    }
    vazioMsg.classList.add("hidden");

    pratos.forEach(p => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td class="text-muted small">#${p.id}</td>
            <td class="fw-semibold">${p.nome}</td>
            <td>R$ ${Number(p.preco).toFixed(2).replace(".", ",")}</td>
            <td class="text-muted small">${p.descricao || ""}</td>
            <td class="acoes-td">
                <button class="btn btn-outline-dark btn-sm rounded-0 text-uppercase tracking-wide edit"
                    data-id="${p.id}" data-nome="${p.nome}" data-preco="${p.preco}"
                    data-descricao="${p.descricao || ''}">Editar</button>
                <button class="btn btn-dark btn-sm rounded-0 text-uppercase tracking-wide"
                    data-delete="${p.id}">Excluir</button>
            </td>
        `;
        corpoTabela.appendChild(tr);
    });

    corpoTabela.querySelectorAll("[data-delete]").forEach(btn => {
        btn.addEventListener("click", async () => {
            if (confirm("Deseja realmente excluir este prato?")) {
                const resp = await fetchAutenticado(`${API}/${btn.dataset.delete}`, { method: "DELETE" });
                if (!resp.ok) {
                    const msg = await extrairErro(resp, "Não foi possível excluir.");
                    alert("Erro: " + msg);
                    return;
                }
                carregarPratos();
                carregarSelectPratos();
            }
        });
    });

    corpoTabela.querySelectorAll(".edit").forEach(btn => {
        btn.addEventListener("click", () => {
            preencherFormulario({
                id: btn.dataset.id,
                nome: btn.dataset.nome,
                preco: btn.dataset.preco,
                descricao: btn.dataset.descricao
            });
        });
    });
}

function preencherFormulario(p) {
    editando = true;
    pratoIdInput.value = p.id;
    nomeInput.value = p.nome;
    precoInput.value = Number(p.preco).toFixed(2);
    descricaoInput.value = p.descricao;

    formTitulo.textContent = `Editar Prato #${p.id}`;
    btnSalvar.textContent = "Atualizar";
    btnCancelar.classList.remove("hidden");
    nomeInput.focus();
}

function resetarFormulario() {
    editando = false;
    form.reset();
    pratoIdInput.value = "";
    formTitulo.textContent = "Adicionar Prato";
    btnSalvar.textContent = "Salvar";
    btnCancelar.classList.add("hidden");
}

btnCancelar.addEventListener("click", resetarFormulario);

form.addEventListener("submit", async (e) => {
    e.preventDefault();

    const payload = {
        nome: nomeInput.value.trim(),
        preco: precoInput.value,
        descricao: descricaoInput.value.trim()
    };

    if (!payload.nome) {
        alert("Informe o nome do prato.");
        return;
    }
    if (payload.nome.length > 100) {
        alert("O nome do prato não pode exceder 100 caracteres.");
        return;
    }
    if (payload.preco === "" || Number(payload.preco) < 0 || isNaN(Number(payload.preco))) {
        alert("Informe um preço válido (não negativo).");
        return;
    }
    if (!payload.descricao) {
        alert("Informe a descrição.");
        return;
    }
    if (payload.descricao.length > 255) {
        alert("A descrição não pode exceder 255 caracteres.");
        return;
    }

    let resp;
    if (editando) {
        resp = await fetchAutenticado(`${API}/${pratoIdInput.value}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
    } else {
        resp = await fetchAutenticado(API, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
    }

    if (!resp.ok) {
        const msg = await extrairErro(resp, "Não foi possível salvar o prato.");
        alert("Erro: " + msg);
        return;
    }

    resetarFormulario();
    carregarPratos();
    carregarSelectPratos();
});

// ================= FILTRO =================

btnFiltrar.addEventListener("click", carregarPratos);

btnLimparFiltro.addEventListener("click", () => {
    filtroNome.value = "";
    filtroMin.value = "";
    filtroMax.value = "";
    carregarPratos();
});

[filtroNome, filtroMin, filtroMax].forEach(input => {
    input.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
            e.preventDefault();
            carregarPratos();
        }
    });
});

// ================= PEDIDOS =================

async function carregarPedidos() {
    try {
        const resp = await fetchAutenticado(API_PEDIDOS, { cache: "no-store" });
        if (!resp.ok) throw new Error("Erro na API: " + resp.status);
        const pedidos = await resp.json();
        renderizarPedidos(pedidos);
    } catch (e) {
        console.error("Erro ao carregar pedidos:", e);
    }
    carregarFaturamento();
}

function renderizarPedidos(pedidos) {
    corpoTabelaPedidos.innerHTML = "";

    if (!pedidos || pedidos.length === 0) {
        vazioPedidos.classList.remove("hidden");
        return;
    }
    vazioPedidos.classList.add("hidden");

    pedidos.forEach(p => {
        const itensTexto = (p.itens || []).map(i =>
            `<div class="small text-muted">${i.nome} <span class="text-dark">R$ ${Number(i.preco).toFixed(2).replace(".", ",")}</span></div>`
        ).join("");

        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td class="fw-semibold">#${p.numero}</td>
            <td class="small text-muted">${p.dataPedido || "-"}</td>
            <td>${itensTexto || "-"}</td>
            <td>R$ ${Number(p.total).toFixed(2).replace(".", ",")}</td>
            <td>${p.pago ? '<span class="badge bg-dark rounded-0 text-uppercase tracking-wide">Pago</span>' : '<span class="badge bg-light text-dark border rounded-0 text-uppercase tracking-wide">Pendente</span>'}</td>
            <td class="text-end">
                ${!p.pago ? `<button class="btn btn-dark btn-sm rounded-0 text-uppercase tracking-wide" data-pagar="${p.numero}">Pagar</button>` : ""}
            </td>
        `;
        corpoTabelaPedidos.appendChild(tr);
    });

    corpoTabelaPedidos.querySelectorAll("[data-pagar]").forEach(btn => {
        btn.addEventListener("click", async () => {
            const resp = await fetchAutenticado(`${API_PEDIDOS}/${btn.dataset.pagar}/pagar`, { method: "POST" });
            if (!resp.ok) {
                const msg = await extrairErro(resp, "Não foi possível pagar o pedido.");
                alert("Erro: " + msg);
                return;
            }
            carregarPedidos();
        });
    });
}

async function carregarFaturamento() {
    try {
        const resp = await fetchAutenticado(API_FATURAMENTO, { cache: "no-store" });
        const data = await resp.json();
        faturamentoTotalSpan.textContent = Number(data.faturamento).toFixed(2).replace(".", ",");
    } catch (e) {
        console.error("Erro ao carregar faturamento:", e);
    }
}

async function carregarSelectPratos() {
    try {
        const resp = await fetchAutenticado(API, { cache: "no-store" });
        const pratos = await resp.json();
        selectPrato.innerHTML = pratos.map(p =>
            `<option value="${p.id}">${p.nome} — R$ ${Number(p.preco).toFixed(2).replace(".", ",")}</option>`
        ).join("");
    } catch (e) {
        console.error("Erro ao carregar select de pratos:", e);
    }
}

btnNovoPedido.addEventListener("click", async () => {
    const resp = await fetchAutenticado(API_PEDIDOS, { method: "POST" });
    if (!resp.ok) {
        const msg = await extrairErro(resp, "Não foi possível criar o pedido.");
        alert("Erro: " + msg);
        return;
    }
    const data = await resp.json();
    pedidoAtivo = { numero: data.numero, itens: [], total: 0, pago: false };
    pedidoNumeroSpan.textContent = pedidoAtivo.numero;
    areaPedidoAtivo.classList.remove("hidden");
    atualizarPedidoAtivo();
    await carregarSelectPratos();
    carregarPedidos();
});

btnFecharPedido.addEventListener("click", () => {
    pedidoAtivo = null;
    areaPedidoAtivo.classList.add("hidden");
});

btnAddItem.addEventListener("click", async () => {
    if (!pedidoAtivo) return;
    const pratoId = selectPrato.value;
    if (!pratoId) return;

    const respAdd = await fetchAutenticado(`${API_PEDIDOS}/${pedidoAtivo.numero}/itens`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ pratoId })
    });

    if (!respAdd.ok) {
        const msg = await extrairErro(respAdd, "Falha ao adicionar item.");
        alert("Erro: " + msg);
        return;
    }

    const resp = await fetchAutenticado(`${API_PEDIDOS}/${pedidoAtivo.numero}`, { cache: "no-store" });
    pedidoAtivo = await resp.json();
    atualizarPedidoAtivo();
    carregarPedidos();
});

btnPagarPedido.addEventListener("click", async () => {
    if (!pedidoAtivo) return;
    const resp = await fetchAutenticado(`${API_PEDIDOS}/${pedidoAtivo.numero}/pagar`, { method: "POST" });
    if (!resp.ok) {
        const msg = await extrairErro(resp, "Não foi possível pagar o pedido.");
        alert("Erro: " + msg);
        return;
    }
    pedidoAtivo = null;
    areaPedidoAtivo.classList.add("hidden");
    carregarPedidos();
});

function atualizarPedidoAtivo() {
    listaItensPedido.innerHTML = "";
    (pedidoAtivo.itens || []).forEach(item => {
        const li = document.createElement("li");
        li.innerHTML = `<span>${item.nome}</span><span class="fw-semibold">R$ ${Number(item.preco).toFixed(2).replace(".", ",")}</span>`;
        listaItensPedido.appendChild(li);
    });
    pedidoTotalSpan.textContent = Number(pedidoAtivo.total).toFixed(2).replace(".", ",");
}

// ================= RELATÓRIOS =================

const API_REL_FATURAMENTO = "/api/relatorios/faturamento";
const API_REL_MAIS_VENDIDOS = "/api/relatorios/mais-vendidos";
const API_REL_FATURAMENTO_DIA = "/api/relatorios/faturamento-por-dia";

async function consultarFaturamentoPeriodo() {
    const params = new URLSearchParams();
    if (relInicio && relInicio.value) params.append("inicio", relInicio.value);
    if (relFim && relFim.value) params.append("fim", relFim.value);

    try {
        const resp = await fetchAutenticado(`${API_REL_FATURAMENTO}?${params.toString()}`);
        if (!resp.ok) {
            alert("Erro ao consultar faturamento.");
            return;
        }
        const data = await resp.json();
        relTotalPeriodo.textContent = Number(data.faturamento).toFixed(2).replace(".", ",");
    } catch (e) {
        console.error("Erro ao consultar faturamento por período:", e);
    }
}

async function carregarMaisVendidos() {
    if (!corpoMaisVendidos) return;
    try {
        const resp = await fetchAutenticado(API_REL_MAIS_VENDIDOS);
        if (!resp.ok) return;
        const lista = await resp.json();
        corpoMaisVendidos.innerHTML = lista.map(r => `
            <tr>
                <td class="fw-semibold">${r.nome}</td>
                <td>${r.quantidade}</td>
                <td>R$ ${Number(r.total).toFixed(2).replace(".", ",")}</td>
            </tr>
        `).join("") || `<tr><td colspan="3" class="text-muted">Nenhum dado.</td></tr>`;
    } catch (e) {
        console.error("Erro ao carregar mais vendidos:", e);
    }
}

async function carregarFaturamentoPorDia() {
    if (!corpoFaturamentoDia) return;
    try {
        const resp = await fetchAutenticado(API_REL_FATURAMENTO_DIA);
        if (!resp.ok) return;
        const lista = await resp.json();
        corpoFaturamentoDia.innerHTML = lista.map(r => `
            <tr>
                <td>${r.dia}</td>
                <td>R$ ${Number(r.total).toFixed(2).replace(".", ",")}</td>
            </tr>
        `).join("") || `<tr><td colspan="2" class="text-muted">Nenhum dado.</td></tr>`;
    } catch (e) {
        console.error("Erro ao carregar faturamento por dia:", e);
    }
}

if (btnRelFaturamento) {
    btnRelFaturamento.addEventListener("click", consultarFaturamentoPeriodo);
}

// ================= CRUD DE USUÁRIOS =================

async function carregarUsuarios() {
    if (!corpoUsuarios) return;
    try {
        const resp = await fetchAutenticado(API_USUARIOS, { cache: "no-store" });
        if (!resp.ok) return;
        const usuarios = await resp.json();
        corpoUsuarios.innerHTML = usuarios.map(u => `
            <tr>
                <td class="text-muted small">#${u.id}</td>
                <td class="fw-semibold">${u.username}</td>
                <td class="text-end">
                    <button class="btn btn-outline-dark btn-sm rounded-0 text-uppercase tracking-wide edit-user"
                        data-id="${u.id}" data-username="${u.username}">Editar</button>
                    <button class="btn btn-dark btn-sm rounded-0 text-uppercase tracking-wide"
                        data-delete-user="${u.id}">Excluir</button>
                </td>
            </tr>
        `).join("") || `<tr><td colspan="3" class="text-muted">Nenhum usuário.</td></tr>`;

        corpoUsuarios.querySelectorAll("[data-delete-user]").forEach(btn => {
            btn.addEventListener("click", async () => {
                if (confirm("Deseja realmente excluir este usuário?")) {
                    const resp = await fetchAutenticado(`${API_USUARIOS}/${btn.dataset.deleteUser}`, { method: "DELETE" });
                    if (!resp.ok) {
                        const msg = await extrairErro(resp, "Não foi possível excluir.");
                        alert("Erro: " + msg);
                        return;
                    }
                    carregarUsuarios();
                }
            });
        });

        corpoUsuarios.querySelectorAll(".edit-user").forEach(btn => {
            btn.addEventListener("click", async () => {
                const id = btn.dataset.id;
                const novoNome = prompt("Novo username (deixe vazio para não alterar):", btn.dataset.username);
                if (novoNome === null) return;
                const novaSenhaVal = prompt("Nova senha (deixe vazio para não alterar):");
                if (novaSenhaVal === null) return;

                const payload = {};
                if (novoNome.trim()) payload.username = novoNome.trim();
                if (novaSenhaVal.trim()) payload.senha = novaSenhaVal.trim();

                if (!payload.username && !payload.senha) {
                    alert("Informe username ou senha.");
                    return;
                }

                const resp = await fetchAutenticado(`${API_USUARIOS}/${id}`, {
                    method: "PUT",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(payload)
                });
                if (!resp.ok) {
                    const msg = await extrairErro(resp, "Não foi possível atualizar.");
                    alert("Erro: " + msg);
                    return;
                }
                carregarUsuarios();
            });
        });
    } catch (e) {
        console.error("Erro ao carregar usuários:", e);
    }
}

if (formUsuario) {
    formUsuario.addEventListener("submit", async (e) => {
        e.preventDefault();
        const username = novoUsername.value.trim();
        const senha = novaSenha.value;
        if (!username || !senha) {
            alert("Informe username e senha.");
            return;
        }
        const resp = await fetchAutenticado(API_USUARIOS, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ username, senha })
        });
        if (!resp.ok) {
            const msg = await extrairErro(resp, "Não foi possível inserir usuário.");
            alert("Erro: " + msg);
            return;
        }
        novoUsername.value = "";
        novaSenha.value = "";
        carregarUsuarios();
    });
}

// ================= INICIALIZAÇÃO =================

if (getToken()) {
    mostrarApp();
} else {
    mostrarLogin();
}

