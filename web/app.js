const API = "/api/pratos";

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

let editando = false;

async function carregarPratos() {
    try {
        const resp = await fetch(API, { cache: "no-store" });
        if (!resp.ok) throw new Error("Erro na API: " + resp.status);

        const texto = await resp.text();
        console.log("Resposta da API:", texto);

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
        corpoTabela.innerHTML = `<tr><td colspan="5">Erro ao carregar cardápio: ${e.message}</td></tr>`;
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
            <td>${p.id}</td>
            <td>${p.nome}</td>
           <td>R$ ${Number(p.preco).toFixed(2).replace(".", ",")}</td>
            <td>${p.descricao || ""}</td>
            <td class="acoes-td">
                <button class="btn small edit" data-id="${p.id}" data-nome="${p.nome}" data-preco="${p.preco}" data-descricao="${p.descricao || ''}">Editar</button>
                <button class="btn small danger" data-delete="${p.id}">Excluir</button>
            </td>
        `;
        corpoTabela.appendChild(tr);
    });

    corpoTabela.querySelectorAll("[data-delete]").forEach(btn => {
        btn.addEventListener("click", async () => {
            if (confirm("Deseja realmente excluir este prato?")) {
                await fetch(`${API}/${btn.dataset.delete}`, { method: "DELETE" });
                carregarPratos();
            }
        });
    });

    corpoTabela.querySelectorAll(".btn.edit").forEach(btn => {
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

    if (editando) {
        await fetch(`${API}/${pratoIdInput.value}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
    } else {
        await fetch(API, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
    }

    resetarFormulario();
    carregarPratos();
});

// Carrega o cardápio ao abrir a página
carregarPratos();