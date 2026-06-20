const api = {
  async get(path) {
    const response = await fetch(path);
    return parseResponse(response);
  },
  async post(path, body) {
    const response = await fetch(path, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
    return parseResponse(response);
  }
};

const state = {
  owners: [],
  spaces: [],
  records: [],
  statistics: {}
};

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => Array.from(document.querySelectorAll(selector));

async function parseResponse(response) {
  const json = await response.json();
  if (!response.ok || !json.success) {
    throw new Error(json.message || "请求失败");
  }
  return json.data;
}

function showMessage(selector, text, error = false) {
  const element = $(selector);
  element.textContent = text;
  element.classList.toggle("error", error);
}

function badge(text, type) {
  return `<span class="badge ${type}">${text}</span>`;
}

function typeName(type) {
  return type === "DEDICATED" ? "专用" : "临时";
}

function statusBadge(record) {
  return record.status === "PARKING" ? badge("停车中", "warn") : badge("已出场", "ok");
}

function spaceStatus(space) {
  return space.free ? badge("空闲", "ok") : badge("占用", "warn");
}

function setDefaultTime() {
  const now = new Date();
  now.setSeconds(0, 0);
  const value = new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  document.querySelector("[name='entryTime']").value = value;
  document.querySelector("[name='exitTime']").value = value;
}

async function loadAll() {
  const [owners, spaces, records, statistics] = await Promise.all([
    api.get("/api/owners"),
    api.get("/api/spaces"),
    api.get("/api/records"),
    api.get("/api/statistics")
  ]);
  state.owners = owners;
  state.spaces = spaces;
  state.records = records;
  state.statistics = statistics;
  renderAll();
}

function renderAll() {
  renderMetrics();
  renderSpaceGrid();
  renderOwners();
  renderSpaces();
  renderRecords($("#recordKeyword").value);
}

function renderMetrics() {
  $("#totalSpaces").textContent = state.statistics.totalSpaces ?? 0;
  $("#freeSpaces").textContent = state.statistics.freeSpaces ?? 0;
  $("#temporaryFree").textContent = state.statistics.temporaryFree ?? 0;
  $("#freeRate").textContent = `${state.statistics.freeRate ?? 0}%`;
  $("#totalIncome").textContent = `${state.statistics.totalIncome ?? 0} 元`;
}

function renderSpaceGrid() {
  $("#spaceGrid").innerHTML = state.spaces.map((space) => `
    <div class="space-card ${space.free ? "free" : "used"}">
      <strong>${space.code}</strong>
      <span>${typeName(space.type)} / ${space.area}</span>
      <span>${space.free ? "空闲" : `占用：${space.occupiedByPlate}`}</span>
    </div>
  `).join("");

  const activeRows = state.records
    .filter((record) => record.status === "PARKING")
    .map((record) => `
      <tr>
        <td>${record.plateNumber}</td>
        <td>${record.spaceCode}</td>
        <td>${record.spaceTypeName}</td>
        <td>${record.entryTime}</td>
      </tr>
    `).join("");
  $("#activeRecordRows").innerHTML = activeRows || `<tr><td colspan="4">暂无在场车辆</td></tr>`;
}

function renderOwners() {
  $("#ownerRows").innerHTML = state.owners.map((owner) => `
    <tr>
      <td>${owner.name}</td>
      <td>${owner.phone}</td>
      <td>${owner.plateNumber}</td>
      <td>${owner.carColor}</td>
      <td>${owner.cardNumber}</td>
      <td>${owner.dedicatedSpaceCode || "-"}</td>
    </tr>
  `).join("");

  const dedicated = state.spaces.filter((space) => space.type === "DEDICATED");
  $("#ownerSpaceSelect").innerHTML = `<option value="">无</option>` + dedicated
    .map((space) => `<option value="${space.code}">${space.code}</option>`)
    .join("");
}

function renderSpaces() {
  $("#spaceRows").innerHTML = state.spaces.map((space) => `
    <tr>
      <td>${space.code}</td>
      <td>${space.typeName}</td>
      <td>${space.area}</td>
      <td>${space.rentedByPlate || "-"}</td>
      <td>${space.occupiedByPlate || "-"}</td>
      <td>${spaceStatus(space)}</td>
    </tr>
  `).join("");
}

function renderRecords(keyword = "") {
  const normalized = keyword.trim().toUpperCase();
  const rows = state.records.filter((record) => {
    const text = `${record.plateNumber} ${record.spaceCode} ${record.statusName}`.toUpperCase();
    return !normalized || text.includes(normalized);
  }).map((record) => `
    <tr>
      <td>${record.plateNumber}</td>
      <td>${record.cardNumber}</td>
      <td>${record.spaceCode}</td>
      <td>${record.entryTime}</td>
      <td>${record.exitTime || "-"}</td>
      <td>${record.fee} 元</td>
      <td>${statusBadge(record)}</td>
    </tr>
  `).join("");
  $("#recordRows").innerHTML = rows || `<tr><td colspan="7">暂无记录</td></tr>`;
}

function initNavigation() {
  $$(".nav").forEach((button) => {
    button.addEventListener("click", () => {
      $$(".nav").forEach((item) => item.classList.remove("active"));
      $$(".view").forEach((view) => view.classList.remove("active"));
      button.classList.add("active");
      $(`#${button.dataset.view}`).classList.add("active");
    });
  });
}

function initForms() {
  $("#ownerForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    try {
      await api.post("/api/owners", body);
      event.currentTarget.reset();
      await loadAll();
    } catch (error) {
      alert(error.message);
    }
  });

  $("#spaceForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    try {
      await api.post("/api/spaces", body);
      event.currentTarget.reset();
      await loadAll();
    } catch (error) {
      alert(error.message);
    }
  });

  $("#entryForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    try {
      const record = await api.post("/api/parking/enter", body);
      showMessage("#entryMessage", `${record.plateNumber} 入场成功，分配车位 ${record.spaceCode}，停车卡 ${record.cardNumber}`);
      event.currentTarget.reset();
      setDefaultTime();
      await loadAll();
    } catch (error) {
      showMessage("#entryMessage", error.message, true);
    }
  });

  $("#exitForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    try {
      const record = await api.post("/api/parking/exit", body);
      showMessage("#exitMessage", `${record.plateNumber} 出场成功，应收费用 ${record.fee} 元`);
      event.currentTarget.reset();
      setDefaultTime();
      await loadAll();
    } catch (error) {
      showMessage("#exitMessage", error.message, true);
    }
  });

  $("#recordKeyword").addEventListener("input", (event) => renderRecords(event.target.value));
}

initNavigation();
initForms();
setDefaultTime();
loadAll().catch((error) => alert(error.message));
