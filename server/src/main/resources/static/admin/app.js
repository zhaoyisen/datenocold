const state = {
  models: [],
  selectedId: "",
};

const $ = (id) => document.getElementById(id);

function token() {
  return $("adminToken").value.trim() || localStorage.getItem("datenocold.adminToken") || "";
}

function setNotice(message, error = false) {
  const notice = $("notice");
  notice.textContent = message;
  notice.className = `notice${error ? " error" : ""}${message ? "" : " hidden"}`;
}

async function api(path, options = {}) {
  const adminToken = token();
  if (!adminToken) {
    throw new Error("请先输入 Admin Token");
  }
  localStorage.setItem("datenocold.adminToken", adminToken);
  const response = await fetch(`/api/v1/admin${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      "X-Admin-Token": adminToken,
      ...(options.headers || {}),
    },
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.message || `HTTP ${response.status}`);
  }
  if (response.status === 204) {
    return null;
  }
  return response.json();
}

function emptyModel() {
  return {
    id: "",
    displayName: "",
    baseUrl: "https://api.openai.com/v1",
    modelName: "",
    thinkingModelName: "",
    supportsThinking: false,
    creditCost: 1,
    enabled: true,
    description: "",
    sortOrder: 100,
    apiKeyConfigured: false,
    apiKeyPreview: "",
  };
}

function renderList() {
  const list = $("modelList");
  if (!state.models.length) {
    list.innerHTML = `<div class="notice">暂无模型，点击新增开始配置。</div>`;
    return;
  }
  list.innerHTML = "";
  state.models.forEach((model) => {
    const row = document.createElement("button");
    row.type = "button";
    row.className = `model-row${model.id === state.selectedId ? " active" : ""}`;
    row.innerHTML = `
      <div>
        <div class="model-name">${escapeHtml(model.displayName)}</div>
        <div class="model-meta">${escapeHtml(model.modelName)} · ${model.creditCost} credits · ${model.enabled ? "enabled" : "disabled"}</div>
      </div>
      <span class="pill">${model.supportsThinking ? "thinking" : "normal"}</span>
    `;
    row.addEventListener("click", () => selectModel(model.id));
    list.appendChild(row);
  });
}

function selectModel(id) {
  state.selectedId = id;
  const model = state.models.find((item) => item.id === id) || emptyModel();
  fillForm(model);
  renderList();
}

function fillForm(model) {
  $("id").value = model.id || "";
  $("displayName").value = model.displayName || "";
  $("baseUrl").value = model.baseUrl || "";
  $("modelName").value = model.modelName || "";
  $("thinkingModelName").value = model.thinkingModelName || "";
  $("apiKey").value = "";
  $("creditCost").value = model.creditCost || 1;
  $("sortOrder").value = model.sortOrder || 100;
  $("supportsThinking").checked = Boolean(model.supportsThinking);
  $("enabled").checked = model.enabled !== false;
  $("description").value = model.description || "";
  $("keyState").textContent = model.apiKeyConfigured ? `Key ${model.apiKeyPreview}` : "Key 未配置";
  $("deleteModel").disabled = !model.id;
}

function readForm() {
  return {
    id: $("id").value.trim(),
    displayName: $("displayName").value.trim(),
    baseUrl: $("baseUrl").value.trim(),
    modelName: $("modelName").value.trim(),
    thinkingModelName: $("thinkingModelName").value.trim(),
    apiKey: $("apiKey").value.trim(),
    creditCost: Number($("creditCost").value || 1),
    sortOrder: Number($("sortOrder").value || 100),
    supportsThinking: $("supportsThinking").checked,
    enabled: $("enabled").checked,
    description: $("description").value.trim(),
  };
}

async function loadModels() {
  setNotice("");
  const models = await api("/models");
  state.models = models;
  if (!state.selectedId && models.length) {
    state.selectedId = models[0].id;
  }
  renderList();
  selectModel(state.selectedId || "");
  setNotice("模型配置已加载");
}

async function saveModel(event) {
  event.preventDefault();
  setNotice("");
  const saved = await api("/models", {
    method: "POST",
    body: JSON.stringify(readForm()),
  });
  const index = state.models.findIndex((item) => item.id === saved.id);
  if (index >= 0) {
    state.models[index] = saved;
  } else {
    state.models.push(saved);
  }
  state.selectedId = saved.id;
  renderList();
  fillForm(saved);
  setNotice("模型已保存");
}

async function deleteModel() {
  const id = $("id").value.trim();
  if (!id || !confirm("确认删除这个官方模型配置吗？")) {
    return;
  }
  await api(`/models/${encodeURIComponent(id)}`, { method: "DELETE" });
  state.models = state.models.filter((item) => item.id !== id);
  state.selectedId = state.models[0]?.id || "";
  renderList();
  fillForm(state.models[0] || emptyModel());
  setNotice("模型已删除");
}

function escapeHtml(value) {
  return String(value || "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

$("adminToken").value = localStorage.getItem("datenocold.adminToken") || "";
$("loadModels").addEventListener("click", () => loadModels().catch((error) => setNotice(error.message, true)));
$("newModel").addEventListener("click", () => {
  state.selectedId = "";
  fillForm(emptyModel());
  renderList();
});
$("modelForm").addEventListener("submit", (event) => saveModel(event).catch((error) => setNotice(error.message, true)));
$("deleteModel").addEventListener("click", () => deleteModel().catch((error) => setNotice(error.message, true)));

fillForm(emptyModel());
