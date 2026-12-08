const API_BASE = '/api/manager/checkouts';

// 狀態中文標籤與顏色樣式對照
const STATUS_CONFIG = {
  PENDING: { label: '待初審', badge: 'bg-amber-100 text-amber-800 border-amber-200' },
  RETURNED: { label: '已退回', badge: 'bg-red-100 text-red-800 border-red-200' },
  ONSITE_CHECK_REQUIRED: { label: '需現場檢查', badge: 'bg-purple-100 text-purple-800 border-purple-200' },
  READY_TO_RETURN_KEY: { label: '待歸還鑰匙', badge: 'bg-blue-100 text-blue-800 border-blue-200' },
  APPROVED: { label: '已結案', badge: 'bg-emerald-100 text-emerald-800 border-emerald-200' }
};

const BED_STATUS_BADGE = {
  OCCUPIED: 'bg-slate-200 text-slate-700',
  AVAILABLE: 'bg-emerald-100 text-emerald-800',
  DAMAGED: 'bg-red-100 text-red-800',
  MAINTENANCE: 'bg-orange-100 text-orange-800'
};

// 退回原因列舉 (ReturnReason) 中文對照表
const RETURN_REASON_LABELS = {
  FLOOR_NOT_CLEANED: '地板未清潔',
  TRASH_NOT_REMOVED: '垃圾未清空',
  MATTRESS_DIRTY: '床墊髒污',
  UNCLEAR_PHOTO: '照片模糊不清',
  OTHER: '其他原因'
};

let allApplications = [];
let currentFilter = 'ALL';
let currentAppId = null;

// 共用小工具：取得宿舍名稱（相容巢狀物件或扁平屬性）
function getDormName(app) {
  return app.bed?.room?.dorm?.dormName || app.dorm?.dormName || app.dormName || '-';
}

// ================= 1. 列表頁 (index.html) 邏輯 =================

async function initListPage() {
  try {
    const res = await fetch(API_BASE);
    allApplications = await res.json();
    bindFilterEvents();
    renderApplicationList();
  } catch (err) {
    console.error('載入申請單失敗:', err);
    const tbody = document.getElementById('application-list-body');
    if (tbody) {
      tbody.innerHTML = `<tr><td colspan="9" class="py-8 text-center text-red-600">無法連線至後端 API，請確認 Spring Boot 伺服器是否正在執行。</td></tr>`;
    }
  }
}

function bindFilterEvents() {
  document.querySelectorAll('.filter-btn').forEach(btn => {
    btn.onclick = () => {
      currentFilter = btn.dataset.status;
      document.querySelectorAll('.filter-btn').forEach(b => {
        b.className = 'filter-btn bg-white text-slate-600 hover:bg-slate-100 px-4 py-1.5 rounded-full text-sm font-medium border';
      });
      btn.className = 'filter-btn bg-indigo-600 text-white px-4 py-1.5 rounded-full text-sm font-medium shadow-sm';
      renderApplicationList();
    };
  });
}

function renderApplicationList() {
  const tbody = document.getElementById('application-list-body');
  if (!tbody) return;

  const filtered = currentFilter === 'ALL'
    ? allApplications
    : allApplications.filter(app => app.applicationStatus === currentFilter);

  if (filtered.length === 0) {
    tbody.innerHTML = `<tr><td colspan="9" class="py-12 text-center text-slate-400">此篩選條件下目前沒有申請單</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map(app => {
    const st = STATUS_CONFIG[app.applicationStatus] || { label: app.applicationStatus, badge: 'bg-gray-100' };
    const dormName = getDormName(app);

    // 組合備註或退回原因顯示
    let noteHtml = '<span class="text-slate-300">-</span>';
    if (app.reqOnsiteCheckNote) {
      noteHtml = `<span class="inline-block text-xs bg-purple-50 text-purple-800 px-2 py-0.5 rounded">現場備註：${app.reqOnsiteCheckNote}</span>`;
    } else if (app.returnReasons?.length) {
      const reasonsText = app.returnReasons.map(r => RETURN_REASON_LABELS[r] || r).join('、');
      noteHtml = `<span class="inline-block text-xs bg-red-50 text-red-700 px-2 py-0.5 rounded">退件：${reasonsText}</span>`;
    }

    return `
      <tr onclick="window.location.href='detail.html?id=${app.applicationID}'" class="hover:bg-indigo-50/50 cursor-pointer transition">
        <td class="py-3.5 px-4 font-mono font-bold text-indigo-700 whitespace-nowrap">${app.applicationID}</td>
        <td class="py-3.5 px-4 font-medium text-slate-800 whitespace-nowrap">${app.student?.name || '-'}</td>
        <td class="py-3.5 px-4 text-slate-600 whitespace-nowrap">${app.student?.studentID || '-'}</td>
        <td class="py-3.5 px-4 font-medium text-slate-700 whitespace-nowrap">${dormName}</td>
        <td class="py-3.5 px-4 font-medium text-slate-700 whitespace-nowrap">${app.bed?.bedNumber || '-'}</td>
        <td class="py-3.5 px-4 text-xs text-slate-500 whitespace-nowrap">${formatDateTime(app.appliSubmitTime)}</td>
        <td class="py-3.5 px-4 whitespace-nowrap">
          <span class="px-2.5 py-1 rounded-full text-xs font-semibold border ${st.badge}">${st.label}</span>
        </td>
        <td class="py-3.5 px-4 max-w-xs truncate">${noteHtml}</td>
        <td class="py-3.5 px-4 text-right whitespace-nowrap">
          <a href="detail.html?id=${app.applicationID}" class="inline-flex items-center px-3 py-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-lg text-xs font-semibold transition">
            審核 →
          </a>
        </td>
      </tr>
    `;
  }).join('');
}

// ================= 2. 詳情頁 (detail.html) 邏輯 =================

async function initDetailPage() {
  const params = new URLSearchParams(window.location.search);
  currentAppId = params.get('id');
  if (!currentAppId) {
    window.location.href = 'index.html';
    return;
  }
  document.getElementById('header-app-id').textContent = `申請單編號：${currentAppId}`;

  try {
    const res = await fetch(API_BASE);
    const list = await res.json();
    const app = list.find(item => item.applicationID === currentAppId);
    if (!app) {
      document.getElementById('detail-container').innerHTML = `<p class="text-red-600">找不到申請單 ${currentAppId}</p>`;
      return;
    }
    renderDetailContent(app);
  } catch (err) {
    console.error('載入詳情失敗:', err);
  }
}

function renderDetailContent(app) {
  const st = STATUS_CONFIG[app.applicationStatus] || { label: app.applicationStatus, badge: 'bg-gray-100' };
  const isPending = app.applicationStatus === 'PENDING';
  const dormName = getDormName(app);

  document.getElementById('detail-container').innerHTML = `
    <!-- 基本資料與狀態面板 -->
    <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm">
      <div class="flex flex-wrap justify-between items-center gap-4 pb-5 border-b border-slate-100">
        <div>
          <span class="text-xs text-slate-400 uppercase tracking-wider">目前申請狀態</span>
          <div class="mt-1">
            <span class="px-3 py-1 rounded-full text-sm font-bold border ${st.badge}">${st.label}</span>
          </div>
        </div>
        ${!isPending ? `
          <div class="flex flex-wrap gap-2.5">
            ${renderActionButtons(app.applicationStatus)}
          </div>` : ''}
      </div>

      <!-- 基本資料欄位 -->
      <div class="grid md:grid-cols-2 gap-6 pt-5 text-sm">
        <div class="space-y-2">
          <h3 class="font-bold text-slate-700 border-l-4 border-indigo-500 pl-2">申請人與床位資訊</h3>
          <p><span class="text-slate-500">學生姓名：</span>${app.student?.name}</p>
          <p><span class="text-slate-500">學號：</span>${app.student?.studentID}</p>
          <p><span class="text-slate-500">聯絡信箱：</span>${app.student?.email}</p>
          <p><span class="text-slate-500">宿舍：</span>${dormName}</p>
          <p><span class="text-slate-500">房間床位：</span>${app.bed?.bedNumber || '-'}</p>
        </div>

        <div class="space-y-2">
          <h3 class="font-bold text-slate-700 border-l-4 border-indigo-500 pl-2">審核紀錄與狀態屬性</h3>
          <p><span class="text-slate-500">提交時間：</span>${formatDateTime(app.appliSubmitTime)}</p>
          <p><span class="text-slate-500">核准結案時間：</span>${app.applicationApprovedTime ? formatDateTime(app.applicationApprovedTime) : '尚未結案'}</p>
          <p><span class="text-slate-500">負責宿管人員：</span>${app.reviewer ? `${app.reviewer.name} (${app.reviewer.managerID})` : '尚未指派'}</p>
          <p><span class="text-slate-500">設備是否損壞：</span>${app.hasDamage ? '<b class="text-red-600">是</b>' : '否'}</p>
          <p><span class="text-slate-500">鑰匙是否遺失：</span>${app.keyLost ? '<b class="text-red-600">是</b>' : '否'}</p>
        </div>
      </div>

      <!-- 條件性提示區塊 -->
      ${app.reqOnsiteCheckNote ? `
        <div class="mt-5 p-4 bg-purple-50 border border-purple-200 rounded-lg text-sm text-purple-900">
          <b>現場檢查備註：</b> ${app.reqOnsiteCheckNote}
        </div>` : ''}

      ${app.returnReasons?.length ? `
        <div class="mt-5 p-4 bg-red-50 border border-red-200 rounded-lg text-sm text-red-900">
          <b>退回原因清單：</b> ${app.returnReasons.map(r => RETURN_REASON_LABELS[r] || r).join('、')}
        </div>` : ''}
    </div>

    <!-- 學生上傳的退宿照片 -->
    <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm">
      <h3 class="font-bold text-slate-700 mb-4">學生上傳之退宿檢查照片</h3>
      <div class="grid sm:grid-cols-2 md:grid-cols-3 gap-4">
        ${(app.photoUrls || []).map(url => `
          <a href="${url}" target="_blank" class="block overflow-hidden rounded-lg border hover:opacity-90">
            <img src="${url}" alt="退宿照片" class="w-full h-48 object-cover">
          </a>
        `).join('')}
      </div>
    </div>

    <!-- 現場檢查舉證照片（若有） -->
    ${app.damageEvidPhotoUrls?.length ? `
      <div class="bg-white rounded-xl border border-red-200 p-6 shadow-sm">
        <h3 class="font-bold text-red-700 mb-4">宿管現場檢查舉證照片</h3>
        <div class="grid sm:grid-cols-2 md:grid-cols-3 gap-4">
          ${app.damageEvidPhotoUrls.map(url => `
            <a href="${url}" target="_blank" class="block overflow-hidden rounded-lg border border-red-300">
              <img src="${url}" alt="損壞舉證" class="w-full h-48 object-cover">
            </a>
          `).join('')}
        </div>
      </div>` : ''}

    <!-- 底部審核操作面板（僅在 PENDING 待初審時顯示三個操作按鈕） -->
    ${isPending ? `
      <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm flex flex-wrap justify-between items-center gap-4">
        <span class="text-sm font-bold text-slate-700">宿管人員初審操作</span>
        <div class="flex flex-wrap justify-end gap-2.5">
          ${renderActionButtons(app.applicationStatus)}
        </div>
      </div>` : ''}
  `;
}

// 嚴格對應狀態機 (State Machine) 允許的轉換按鈕
function renderActionButtons(status) {
  if (status === 'PENDING') {
    return `
      <button onclick="callAction('pass')" class="bg-emerald-600 hover:bg-emerald-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">初審通過</button>
      <button onclick="toggleModal('modal-onsite-req', true)" class="bg-purple-600 hover:bg-purple-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">要求現場檢查</button>
      <button onclick="toggleModal('modal-return', true)" class="bg-red-600 hover:bg-red-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">退回申請</button>
    `;
  }
  if (status === 'ONSITE_CHECK_REQUIRED') {
    return `
      <button onclick="toggleModal('modal-onsite-res', true)" class="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">送出現場檢查結果</button>
    `;
  }
  if (status === 'READY_TO_RETURN_KEY') {
    return `
      <button onclick="toggleModal('modal-return-key', true)" class="bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">確認歸還鑰匙並結案</button>
    `;
  }
  return `<span class="text-sm text-slate-400 italic">此狀態目前無管理員可執行之操作</span>`;
}

// ================= 3. API 呼叫與彈窗處理 =================

async function callAction(endpoint, payload = null) {
  try {
    const options = {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' }
    };
    if (payload) options.body = JSON.stringify(payload);

    const res = await fetch(`${API_BASE}/${currentAppId}/${endpoint}`, options);
    const data = await res.json();

    if (!res.ok) {
      alert(`操作失敗：${data.error || '未知錯誤'}`);
      return;
    }
    // 重新渲染最新狀態
    renderDetailContent(data);
  } catch (err) {
    alert('網路請求發生錯誤，請檢查後端連線');
    console.error(err);
  }
}

// 追蹤彈窗的互斥選擇狀態 (null: 尚未選擇)
let selectedHasDamage = null;
let selectedIsKeyLost = null;

function toggleModal(modalId, show) {
  const el = document.getElementById(modalId);
  if (show) {
    if (modalId === 'modal-onsite-res') {
      resetOnsiteModal();
    }
    if (modalId === 'modal-return-key') {
      resetReturnKeyModal();
    }
    el.classList.remove('hidden');
  } else {
    el.classList.add('hidden');
  }
}

function resetOnsiteModal() {
  selectedHasDamage = null;
  const btnNo = document.getElementById('btn-no-damage');
  const btnYes = document.getElementById('btn-has-damage');
  const uploadSec = document.getElementById('damage-upload-section');
  const fileInput = document.getElementById('evid-photo-file');
  const submitBtn = document.getElementById('btn-submit-onsite');

  if (btnNo) btnNo.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (btnYes) btnYes.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (uploadSec) uploadSec.classList.add('hidden');
  if (fileInput) fileInput.value = '';
  if (submitBtn) submitBtn.disabled = true;
}

function selectDamageOption(hasDamage) {
  selectedHasDamage = hasDamage;
  const btnNo = document.getElementById('btn-no-damage');
  const btnYes = document.getElementById('btn-has-damage');
  const uploadSec = document.getElementById('damage-upload-section');
  const fileInput = document.getElementById('evid-photo-file');

  if (hasDamage) {
    btnYes.className = 'p-3 border-2 border-red-500 bg-red-50 rounded-lg text-sm font-bold text-red-700 transition flex flex-col items-center gap-1 shadow-sm';
    btnNo.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-500 hover:bg-slate-50 transition flex flex-col items-center gap-1';
    uploadSec.classList.remove('hidden');
  } else {
    btnNo.className = 'p-3 border-2 border-emerald-500 bg-emerald-50 rounded-lg text-sm font-bold text-emerald-700 transition flex flex-col items-center gap-1 shadow-sm';
    btnYes.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-500 hover:bg-slate-50 transition flex flex-col items-center gap-1';
    uploadSec.classList.add('hidden');
    if (fileInput) fileInput.value = '';
  }

  updateOnsiteSubmitState();
}

function updateOnsiteSubmitState() {
  const submitBtn = document.getElementById('btn-submit-onsite');
  if (selectedHasDamage === null) {
    submitBtn.disabled = true;
    return;
  }
  submitBtn.disabled = false;
}

function resetReturnKeyModal() {
  selectedIsKeyLost = null;
  const btnReturned = document.getElementById('btn-key-returned');
  const btnLost = document.getElementById('btn-key-lost');
  const submitBtn = document.getElementById('btn-submit-return-key');

  if (btnReturned) btnReturned.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (btnLost) btnLost.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (submitBtn) submitBtn.disabled = true;
}

function selectKeyOption(isKeyLost) {
  selectedIsKeyLost = isKeyLost;
  const btnReturned = document.getElementById('btn-key-returned');
  const btnLost = document.getElementById('btn-key-lost');
  const submitBtn = document.getElementById('btn-submit-return-key');

  if (isKeyLost) {
    btnLost.className = 'p-3 border-2 border-amber-500 bg-amber-50 rounded-lg text-sm font-bold text-amber-800 transition flex flex-col items-center gap-1 shadow-sm';
    btnReturned.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-500 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  } else {
    btnReturned.className = 'p-3 border-2 border-emerald-500 bg-emerald-50 rounded-lg text-sm font-bold text-emerald-700 transition flex flex-col items-center gap-1 shadow-sm';
    btnLost.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-500 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  }

  if (submitBtn) submitBtn.disabled = false;
}

function handleReturnSubmit() {
  const reasons = Array.from(document.querySelectorAll('#return-reasons-group input:checked')).map(cb => cb.value);
  if (reasons.length === 0) {
    alert('請至少勾選一項退回原因！');
    return;
  }
  toggleModal('modal-return', false);
  callAction('return', { returnReasons: reasons });
}

function handleOnsiteReqSubmit() {
  const note = document.getElementById('onsite-note-input').value.trim();
  toggleModal('modal-onsite-req', false);
  callAction('onsite-require', { note });
}

async function handleOnsiteResSubmit() {
  if (selectedHasDamage === null) return;

  const hasDamage = selectedHasDamage;
  const fileInput = document.getElementById('evid-photo-file');
  let evidPhotoUrls = [];

  if (hasDamage && fileInput && fileInput.files.length > 0) {
    try {
      for (const file of fileInput.files) {
        const formData = new FormData();
        formData.append('file', file);

        const uploadRes = await fetch(`${API_BASE}/upload`, {
          method: 'POST',
          body: formData
        });
        if (!uploadRes.ok) {
          alert(`照片「${file.name}」上傳失敗！`);
          return;
        }
        const uploadData = await uploadRes.json();
        evidPhotoUrls.push(uploadData.url);
      }
    } catch (err) {
      alert('上傳照片時發生網路錯誤');
      return;
    }
  }

  toggleModal('modal-onsite-res', false);
  callAction('onsite-result', {
    hasDamage,
    evidPhotoUrls
  });
}

function handleReturnKeySubmit() {
  if (selectedIsKeyLost === null) return;
  const isKeyLost = selectedIsKeyLost;
  toggleModal('modal-return-key', false);
  callAction('return-key', { isKeyLost });
}

function formatDateTime(isoStr) {
  if (!isoStr) return '-';
  return isoStr.replace('T', ' ').substring(0, 19);
}