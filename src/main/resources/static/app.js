const API_BASE = '/api/manager/checkouts';

const STATUS_CONFIG = {
  PENDING: { label: '待初審', badge: 'bg-amber-100 text-amber-800 border-amber-200' },
  RETURNED: { label: '已退回', badge: 'bg-red-100 text-red-800 border-red-200' },
  ONSITE_CHECK_REQUIRED: { label: '需現場檢查', badge: 'bg-purple-100 text-purple-800 border-purple-200' },
  READY_TO_RETURN_KEY: { label: '待歸還鑰匙', badge: 'bg-blue-100 text-blue-800 border-blue-200' },
  APPROVED: { label: '已結案', badge: 'bg-emerald-100 text-emerald-800 border-emerald-200' }
};

const BED_STATUS_CONFIG = {
  OCCUPIED: { label: '住宿中', badge: 'bg-slate-200 text-slate-700' },
  AVAILABLE: { label: '空床位（已釋放）', badge: 'bg-emerald-100 text-emerald-800' },
  DAMAGED: { label: '設備損壞', badge: 'bg-red-100 text-red-800' },
  MAINTENANCE: { label: '維修中', badge: 'bg-orange-100 text-orange-800' }
};

const RETURN_REASON_LABELS = {
  FLOOR_NOT_CLEANED: '地板未清潔',
  TRASH_NOT_REMOVED: '垃圾未清空',
  MATTRESS_DIRTY: '床墊髒污',
  UNCLEAR_PHOTO: '照片模糊不清',
  OTHER: '其他原因'
};

const CHECKOUT_PHOTO_LABELS = ['床鋪區域', '書桌區域', '衣櫃區域', '地板區域', '衛浴區域'];

let allApplications = [];
let currentDormInfo = null;
let currentGateAccess = null;
let currentFilter = 'ALL';
let currentAppId = null;
let activeStudentQuery = '';
let lastSearchNotFoundMessage = '';
let selectedHasDamage = null;
let selectedIsKeyLost = null;
let isActionInProgress = false;

function escapeHtml(value) {
  if (value === null || value === undefined) return '';
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function isSafeImageUrl(url) {
  if (typeof url !== 'string') return false;
  const trimmed = url.trim();
  return trimmed.startsWith('https://') || trimmed.startsWith('http://') || trimmed.startsWith('/');
}

function sanitizeImageUrl(url) {
  return isSafeImageUrl(url) ? url.trim() : '';
}

function navigateToDetail(el) {
  const appId = el?.dataset?.appId;
  if (appId) {
    window.location.href = `detail.html?id=${encodeURIComponent(appId)}`;
  }
}

function findRoomNumberByBed(dorm, bedNumber) {
  if (!dorm || !Array.isArray(dorm.rooms) || !bedNumber) return null;
  for (const room of dorm.rooms) {
    if (Array.isArray(room.beds) && room.beds.some(b => b.bedNumber === bedNumber)) {
      return room.roomNumber;
    }
  }
  return null;
}

function hasAuthorizedGateAccess(dorm, studentId) {
  if (!dorm || !Array.isArray(dorm.authorizedStudentIDs) || !studentId) return false;
  const target = studentId.trim().toLowerCase();
  return dorm.authorizedStudentIDs.some(id => typeof id === 'string' && id.trim().toLowerCase() === target);
}

function renderBedStatusBadge(bedStatus) {
  const cfg = BED_STATUS_CONFIG[bedStatus] || { label: bedStatus || '-', badge: 'bg-slate-100 text-slate-600' };
  return `<span class="inline-block px-2 py-0.5 rounded text-xs font-medium ${cfg.badge}">${escapeHtml(cfg.label)}</span>`;
}

function renderGateAccessBadge(isActive) {
  if (isActive) {
    return `<span class="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">● 已開通</span>`;
  }
  return `<span class="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-slate-100 text-slate-600 border border-slate-200">○ 已註銷</span>`;
}

// ================= 1. 列表頁 (index.html) 邏輯 =================

async function initListPage() {
  bindFilterEvents();
  await loadListData();
}

async function refreshListPage() {
  await loadListData();
}

async function loadListData() {
  const tbody = document.getElementById('application-list-body');
  try {
    const queryUrl = activeStudentQuery
      ? `${API_BASE}?studentId=${encodeURIComponent(activeStudentQuery)}`
      : API_BASE;

    const [appsRes, dormRes] = await Promise.all([
      fetch(queryUrl),
      fetch(`${API_BASE}/dorm`)
    ]);

    if (dormRes.ok) {
      currentDormInfo = await dormRes.json();
      renderDormHeaderSummary();
    }

    if (!appsRes.ok) {
      const errData = await appsRes.json().catch(() => ({}));
      allApplications = [];
      if (appsRes.status === 404) {
        lastSearchNotFoundMessage = errData.error || '查無住宿資料';
        showSearchFeedback(
          `${lastSearchNotFoundMessage}，請確認學號後重新輸入，或點選「清除條件」返回全部申請列表。`,
          'error'
        );
        renderApplicationList();
        return;
      }
      throw new Error(errData.error || '載入申請單失敗');
    }

    lastSearchNotFoundMessage = '';
    allApplications = await appsRes.json();

    if (activeStudentQuery) {
      const hasApproved = allApplications.some(app => app.applicationStatus === 'APPROVED');
      if (hasApproved) {
        showSearchFeedback(
          `學號 ${activeStudentQuery} 目前住宿狀態為「已退宿（已結案）」，不得重複辦理退宿。`,
          'info'
        );
      } else {
        showSearchFeedback(`已顯示學號 ${activeStudentQuery} 的退宿申請資料（共 ${allApplications.length} 筆）。`, 'success');
      }
    } else {
      hideSearchFeedback();
    }

    renderApplicationList();
  } catch (err) {
    console.error('載入申請單失敗:', err);
    if (tbody) {
      tbody.innerHTML = `<tr><td colspan="10" class="py-8 text-center text-red-600">無法連線至後端 API，請確認 Spring Boot 伺服器是否正在執行。</td></tr>`;
    }
  }
}

function renderDormHeaderSummary() {
  if (!currentDormInfo) return;
  const headerBadge = document.getElementById('header-dorm-badge');
  const summaryEl = document.getElementById('dorm-summary-text');
  const authCount = Array.isArray(currentDormInfo.authorizedStudentIDs)
    ? currentDormInfo.authorizedStudentIDs.length
    : 0;
  const roomCount = Array.isArray(currentDormInfo.rooms) ? currentDormInfo.rooms.length : 0;

  if (headerBadge) {
    headerBadge.textContent = `${currentDormInfo.dormName} (${currentDormInfo.dormID})`;
  }
  if (summaryEl) {
    summaryEl.innerHTML = `管轄宿舍：<b class="text-slate-700">${escapeHtml(currentDormInfo.dormName)} (${escapeHtml(currentDormInfo.dormID)})</b> ｜ 共 <b>${roomCount}</b> 間寢室 ｜ 目前門禁授權：<b class="text-emerald-700">${authCount} 人</b>`;
  }
}

async function handleStudentSearch(event) {
  if (event) event.preventDefault();
  const input = document.getElementById('student-search-input');
  const clearBtn = document.getElementById('btn-clear-search');
  const keyword = input ? input.value.trim() : '';

  if (!keyword) {
    clearStudentSearch();
    return;
  }

  activeStudentQuery = keyword;
  if (clearBtn) clearBtn.classList.remove('hidden');
  setActiveFilterTab('ALL');
  await loadListData();
}

async function clearStudentSearch() {
  const input = document.getElementById('student-search-input');
  const clearBtn = document.getElementById('btn-clear-search');
  activeStudentQuery = '';
  lastSearchNotFoundMessage = '';
  if (input) input.value = '';
  if (clearBtn) clearBtn.classList.add('hidden');
  hideSearchFeedback();
  await loadListData();
}

function showSearchFeedback(message, type) {
  const el = document.getElementById('search-feedback');
  if (!el) return;
  const styles = {
    error: 'bg-red-50 border-red-200 text-red-800',
    info: 'bg-amber-50 border-amber-200 text-amber-800',
    success: 'bg-indigo-50 border-indigo-200 text-indigo-800'
  };
  el.className = `mt-3 p-3 rounded-lg border text-xs font-medium flex flex-wrap justify-between items-center gap-2 ${styles[type] || styles.info}`;
  el.innerHTML = `
    <span>${escapeHtml(message)}</span>
    <button type="button" onclick="clearStudentSearch()" class="underline font-semibold hover:opacity-80">顯示全部申請</button>
  `;
}

function hideSearchFeedback() {
  const el = document.getElementById('search-feedback');
  if (el) {
    el.className = 'hidden mt-3';
    el.innerHTML = '';
  }
}

function setActiveFilterTab(status) {
  currentFilter = status;
  document.querySelectorAll('.filter-btn').forEach(b => {
    if (b.dataset.status === status) {
      b.className = 'filter-btn bg-indigo-600 text-white px-4 py-1.5 rounded-full text-sm font-medium shadow-sm';
    } else {
      b.className = 'filter-btn bg-white text-slate-600 hover:bg-slate-100 px-4 py-1.5 rounded-full text-sm font-medium border';
    }
  });
}

function bindFilterEvents() {
  document.querySelectorAll('.filter-btn').forEach(btn => {
    btn.onclick = () => {
      setActiveFilterTab(btn.dataset.status);
      renderApplicationList();
    };
  });
}

function renderApplicationList() {
  const tbody = document.getElementById('application-list-body');
  if (!tbody) return;

  if (lastSearchNotFoundMessage) {
    tbody.innerHTML = `<tr><td colspan="10" class="py-12 text-center text-red-500 font-medium">${escapeHtml(lastSearchNotFoundMessage)}</td></tr>`;
    return;
  }

  const filtered = currentFilter === 'ALL'
    ? allApplications
    : allApplications.filter(app => app.applicationStatus === currentFilter);

  if (filtered.length === 0) {
    tbody.innerHTML = `<tr><td colspan="10" class="py-12 text-center text-slate-400">此篩選條件下目前沒有申請單</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map(app => {
    const st = STATUS_CONFIG[app.applicationStatus] || { label: app.applicationStatus, badge: 'bg-gray-100' };
    const studentId = app.student?.studentID || '';
    const gateActive = hasAuthorizedGateAccess(currentDormInfo, studentId);

    let noteHtml = '<span class="text-slate-300">-</span>';
    if (app.reqOnsiteCheckNote) {
      noteHtml = `<span class="inline-block text-xs bg-purple-50 text-purple-800 px-2 py-0.5 rounded">現場備註：${escapeHtml(app.reqOnsiteCheckNote)}</span>`;
    } else if (app.returnReasons?.length) {
      const reasonsText = app.returnReasons.map(r => RETURN_REASON_LABELS[r] || r).join('、');
      noteHtml = `<span class="inline-block text-xs bg-red-50 text-red-700 px-2 py-0.5 rounded">退件：${escapeHtml(reasonsText)}</span>`;
    }

    const appIdEsc = escapeHtml(app.applicationID);
    return `
      <tr data-app-id="${appIdEsc}" onclick="navigateToDetail(this)" class="hover:bg-indigo-50/50 cursor-pointer transition">
        <td class="py-3.5 px-4 font-mono font-bold text-indigo-700 whitespace-nowrap">${appIdEsc}</td>
        <td class="py-3.5 px-4 font-medium text-slate-800 whitespace-nowrap">${escapeHtml(app.student?.name || '-')}</td>
        <td class="py-3.5 px-4 text-slate-600 font-mono whitespace-nowrap">${escapeHtml(studentId || '-')}</td>
        <td class="py-3.5 px-4 whitespace-nowrap">
          <div class="flex items-center gap-1.5">
            <span class="font-medium text-slate-700">${escapeHtml(app.bed?.bedNumber || '-')}</span>
            ${renderBedStatusBadge(app.bed?.bedStatus)}
          </div>
        </td>
        <td class="py-3.5 px-4 whitespace-nowrap">${renderGateAccessBadge(gateActive)}</td>
        <td class="py-3.5 px-4 text-xs text-slate-500 whitespace-nowrap">${escapeHtml(formatDateTime(app.appliSubmitTime))}</td>
        <td class="py-3.5 px-4 whitespace-nowrap">
          <span class="px-2.5 py-1 rounded-full text-xs font-semibold border ${st.badge}">${escapeHtml(st.label)}</span>
        </td>
        <td class="py-3.5 px-4 max-w-xs truncate">${noteHtml}</td>
        <td class="py-3.5 px-4 text-center text-xs text-slate-500 whitespace-nowrap">${app.photoUrls?.length || 0} 張</td>
        <td class="py-3.5 px-4 text-right whitespace-nowrap">
          <a href="detail.html?id=${encodeURIComponent(app.applicationID)}" onclick="event.stopPropagation()" class="inline-flex items-center px-3 py-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-lg text-xs font-semibold transition">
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
    const [appRes, dormRes] = await Promise.all([
      fetch(`${API_BASE}/${encodeURIComponent(currentAppId)}`),
      fetch(`${API_BASE}/dorm`)
    ]);

    if (!appRes.ok) {
      const err = await appRes.json().catch(() => ({}));
      document.getElementById('detail-container').innerHTML = `
        <div class="bg-white rounded-xl border border-red-200 p-6 text-center space-y-3">
          <p class="text-red-600 font-semibold">${escapeHtml(err.error || `找不到申請單 ${currentAppId}`)}</p>
          <a href="index.html" class="inline-block px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm">返回申請列表</a>
        </div>
      `;
      return;
    }

    const app = await appRes.json();
    if (dormRes.ok) {
      currentDormInfo = await dormRes.json();
    }

    await refreshGateAccess(app.student?.studentID);
    renderDetailContent(app);
  } catch (err) {
    console.error('載入詳情失敗:', err);
    document.getElementById('detail-container').innerHTML = `
      <div class="bg-white rounded-xl border border-red-200 p-6 text-red-600">
        載入申請詳情失敗，請確認後端伺服器是否正在執行。
      </div>
    `;
  }
}

async function refreshGateAccess(studentId) {
  if (!studentId) {
    currentGateAccess = null;
    return;
  }
  try {
    const res = await fetch(`${API_BASE}/gate-access/${encodeURIComponent(studentId)}`);
    if (res.ok) {
      currentGateAccess = await res.json();
    }
  } catch (err) {
    console.error('查詢門禁權限失敗:', err);
  }
}

function renderDetailContent(app) {
  const st = STATUS_CONFIG[app.applicationStatus] || { label: app.applicationStatus, badge: 'bg-gray-100' };
  const isPending = app.applicationStatus === 'PENDING';
  const isApproved = app.applicationStatus === 'APPROVED';

  const dormLabel = currentDormInfo
    ? `${currentDormInfo.dormName} (${currentDormInfo.dormID})`
    : (app.reviewer?.dorm ? `${app.reviewer.dorm.dormName} (${app.reviewer.dorm.dormID})` : '-');

  const roomNumber = findRoomNumberByBed(currentDormInfo, app.bed?.bedNumber)
    || (app.bed?.bedNumber && app.bed.bedNumber.includes('-') ? app.bed.bedNumber.split('-')[0] : '-');

  const gateActive = currentGateAccess !== null
    ? Boolean(currentGateAccess.hasGateAccess)
    : hasAuthorizedGateAccess(currentDormInfo, app.student?.studentID);

  document.getElementById('detail-container').innerHTML = `
    ${isApproved ? `
      <div class="p-4 bg-emerald-50 border border-emerald-200 rounded-xl text-sm text-emerald-900 flex items-center gap-2">
        <span>✅</span>
        <span>此申請單已完成退宿結案（<b>已退宿</b>），床位狀態已更新且該生宿舍門禁權限已自動註銷，不得重複辦理。</span>
      </div>` : ''}

    <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm">
      <div class="flex flex-wrap justify-between items-center gap-4 pb-5 border-b border-slate-100">
        <div>
          <span class="text-xs text-slate-400 uppercase tracking-wider">目前申請狀態</span>
          <div class="mt-1 flex flex-wrap items-center gap-2">
            <span class="px-3 py-1 rounded-full text-sm font-bold border ${st.badge}">${escapeHtml(st.label)}</span>
            ${renderGateAccessBadge(gateActive)}
          </div>
        </div>
        ${!isPending ? `
          <div class="flex flex-wrap gap-2.5">
            ${renderActionButtons(app.applicationStatus)}
          </div>` : ''}
      </div>

      <div class="grid md:grid-cols-2 gap-6 pt-5 text-sm">
        <div class="space-y-2">
          <h3 class="font-bold text-slate-700 border-l-4 border-indigo-500 pl-2">申請人與住宿位置</h3>
          <p><span class="text-slate-500">學生姓名：</span>${escapeHtml(app.student?.name || '-')}</p>
          <p><span class="text-slate-500">學號：</span><span class="font-mono">${escapeHtml(app.student?.studentID || '-')}</span></p>
          <p><span class="text-slate-500">聯絡信箱：</span>${escapeHtml(app.student?.email || '-')}</p>
          <p><span class="text-slate-500">宿舍棟別：</span><b>${escapeHtml(dormLabel)}</b></p>
          <p><span class="text-slate-500">房號 / 床位：</span><b>${escapeHtml(roomNumber)} 房 / ${escapeHtml(app.bed?.bedNumber || '-')}</b> ${renderBedStatusBadge(app.bed?.bedStatus)}</p>
          <p><span class="text-slate-500">門禁權限：</span>${renderGateAccessBadge(gateActive)}</p>
        </div>

        <div class="space-y-2">
          <h3 class="font-bold text-slate-700 border-l-4 border-indigo-500 pl-2">審核紀錄與狀態屬性</h3>
          <p><span class="text-slate-500">提交時間：</span>${escapeHtml(formatDateTime(app.appliSubmitTime))}</p>
          <p><span class="text-slate-500">核准結案時間：</span>${app.applicationApprovedTime ? escapeHtml(formatDateTime(app.applicationApprovedTime)) : '尚未結案'}</p>
          <p><span class="text-slate-500">負責宿管人員：</span>${app.reviewer ? `${escapeHtml(app.reviewer.name)} (${escapeHtml(app.reviewer.managerID)})` : '尚未指派'}</p>
          <p><span class="text-slate-500">設備是否損壞：</span>${app.hasDamage ? '<b class="text-red-600">是</b>' : '否'}</p>
          <p><span class="text-slate-500">鑰匙是否遺失：</span>${app.keyLost ? '<b class="text-red-600">是</b>' : '否'}</p>
        </div>
      </div>

      ${app.reqOnsiteCheckNote ? `
        <div class="mt-5 p-4 bg-purple-50 border border-purple-200 rounded-lg text-sm text-purple-900">
          <b>現場檢查備註：</b> ${escapeHtml(app.reqOnsiteCheckNote)}
        </div>` : ''}

      ${app.returnReasons?.length ? `
        <div class="mt-5 p-4 bg-red-50 border border-red-200 rounded-lg text-sm text-red-900">
          <b>退回原因清單：</b> ${escapeHtml(app.returnReasons.map(r => RETURN_REASON_LABELS[r] || r).join('、'))}
        </div>` : ''}
    </div>

    <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm">
      <div class="flex justify-between items-center mb-4">
        <h3 class="font-bold text-slate-700">學生上傳之退宿檢查照片</h3>
        <span class="text-xs text-slate-400">點擊照片可放大檢視</span>
      </div>
      <div class="grid sm:grid-cols-2 md:grid-cols-3 gap-4">
        ${(app.photoUrls || []).map((url, idx) => {
          const safeUrl = sanitizeImageUrl(url);
          if (!safeUrl) return '';
          const caption = CHECKOUT_PHOTO_LABELS[idx] || `退宿照片 #${idx + 1}`;
          return `
            <button type="button" data-url="${escapeHtml(safeUrl)}" data-caption="${escapeHtml(caption)}" onclick="openLightboxFromButton(this)" class="group text-left block overflow-hidden rounded-lg border border-slate-200 hover:border-indigo-400 transition">
              <img src="${escapeHtml(safeUrl)}" alt="${escapeHtml(caption)}" class="w-full h-48 object-cover group-hover:scale-105 transition duration-200">
              <div class="px-3 py-1.5 bg-slate-50 text-xs font-medium text-slate-600">${escapeHtml(caption)}</div>
            </button>
          `;
        }).join('')}
      </div>
    </div>

    ${app.damageEvidPhotoUrls?.length ? `
      <div class="bg-white rounded-xl border border-red-200 p-6 shadow-sm">
        <div class="flex justify-between items-center mb-4">
          <h3 class="font-bold text-red-700">宿管現場檢查舉證照片</h3>
          <span class="text-xs text-red-400">點擊照片可放大檢視</span>
        </div>
        <div class="grid sm:grid-cols-2 md:grid-cols-3 gap-4">
          ${app.damageEvidPhotoUrls.map((url, idx) => {
            const safeUrl = sanitizeImageUrl(url);
            if (!safeUrl) return '';
            const caption = `現場損壞舉證 #${idx + 1}`;
            return `
              <button type="button" data-url="${escapeHtml(safeUrl)}" data-caption="${escapeHtml(caption)}" onclick="openLightboxFromButton(this)" class="group text-left block overflow-hidden rounded-lg border border-red-300 hover:border-red-500 transition">
                <img src="${escapeHtml(safeUrl)}" alt="${escapeHtml(caption)}" class="w-full h-48 object-cover group-hover:scale-105 transition duration-200">
                <div class="px-3 py-1.5 bg-red-50 text-xs font-medium text-red-700">${escapeHtml(caption)}</div>
              </button>
            `;
          }).join('')}
        </div>
      </div>` : ''}

    ${isPending ? `
      <div class="bg-white rounded-xl border border-slate-200 p-6 shadow-sm flex flex-wrap justify-between items-center gap-4">
        <span class="text-sm font-bold text-slate-700">宿管人員初審操作</span>
        <div class="flex flex-wrap justify-end gap-2.5">
          ${renderActionButtons(app.applicationStatus)}
        </div>
      </div>` : ''}
  `;
}

function renderActionButtons(status) {
  if (status === 'PENDING') {
    return `
      <button type="button" onclick="handlePassCheck()" class="bg-emerald-600 hover:bg-emerald-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">初審通過</button>
      <button type="button" onclick="toggleModal('modal-onsite-req', true)" class="bg-purple-600 hover:bg-purple-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">要求現場檢查</button>
      <button type="button" onclick="toggleModal('modal-return', true)" class="bg-red-600 hover:bg-red-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">退回申請</button>
    `;
  }
  if (status === 'ONSITE_CHECK_REQUIRED') {
    return `
      <button type="button" onclick="toggleModal('modal-onsite-res', true)" class="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">送出現場檢查結果</button>
    `;
  }
  if (status === 'READY_TO_RETURN_KEY') {
    return `
      <button type="button" onclick="toggleModal('modal-return-key', true)" class="bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 rounded-lg text-sm font-medium shadow-sm">確認歸還鑰匙並結案</button>
    `;
  }
  return `<span class="text-sm text-slate-400 italic">此狀態目前無管理員可執行之操作</span>`;
}

// ================= 3. API 呼叫、彈窗與燈箱處理 =================

function showToast(message, type = 'success') {
  const toast = document.getElementById('action-toast');
  const textEl = document.getElementById('action-toast-text');
  if (!toast || !textEl) return;

  const styles = type === 'error'
    ? 'bg-red-50 border-red-200 text-red-800'
    : 'bg-emerald-50 border-emerald-200 text-emerald-800';

  toast.className = `mb-6 p-4 rounded-xl border text-sm font-medium shadow-sm flex items-center justify-between gap-4 ${styles}`;
  textEl.textContent = message;
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function hideToast() {
  const toast = document.getElementById('action-toast');
  if (toast) toast.classList.add('hidden');
}

async function callAction(endpoint, payload = null, successMessage = '操作已完成') {
  if (isActionInProgress) return;
  isActionInProgress = true;
  try {
    const options = {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' }
    };
    if (payload) options.body = JSON.stringify(payload);

    const res = await fetch(`${API_BASE}/${encodeURIComponent(currentAppId)}/${endpoint}`, options);
    const data = await res.json().catch(() => ({}));

    if (!res.ok) {
      showToast(`操作失敗：${data.error || '未知錯誤'}`, 'error');
      return;
    }

    const [dormRes] = await Promise.all([
      fetch(`${API_BASE}/dorm`),
      refreshGateAccess(data.student?.studentID)
    ]);
    if (dormRes.ok) {
      currentDormInfo = await dormRes.json();
    }

    renderDetailContent(data);
    showToast(successMessage, 'success');
  } catch (err) {
    showToast('網路請求發生錯誤，請檢查後端連線', 'error');
    console.error(err);
  } finally {
    isActionInProgress = false;
  }
}

function handlePassCheck() {
  if (!confirm('確認所有退宿照片清潔與設備皆符合標準，要將此申請「初審通過」嗎？')) {
    return;
  }
  callAction('pass', null, '初審已通過！狀態已轉為「待歸還鑰匙」，已通知學生至管理室歸還實體鑰匙。');
}

function toggleModal(modalId, show) {
  const el = document.getElementById(modalId);
  if (!el) return;

  if (show) {
    if (modalId === 'modal-return') {
      document.querySelectorAll('#return-reasons-group input[type="checkbox"]').forEach(cb => {
        cb.checked = false;
      });
    }
    if (modalId === 'modal-onsite-req') {
      const noteInput = document.getElementById('onsite-note-input');
      if (noteInput) noteInput.value = '';
    }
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
  const hint = document.getElementById('evid-upload-hint');
  const submitBtn = document.getElementById('btn-submit-onsite');

  if (btnNo) btnNo.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (btnYes) btnYes.className = 'p-3 border-2 border-slate-200 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition flex flex-col items-center gap-1';
  if (uploadSec) uploadSec.classList.add('hidden');
  if (fileInput) fileInput.value = '';
  if (hint) {
    hint.textContent = '請至少選擇 1 張現場損壞舉證圖片（支援 jpg、png、gif、webp）';
    hint.className = 'text-xs text-red-700 mt-1.5';
  }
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
  const fileInput = document.getElementById('evid-photo-file');
  const hint = document.getElementById('evid-upload-hint');

  if (selectedHasDamage === null) {
    submitBtn.disabled = true;
    return;
  }

  if (selectedHasDamage === true) {
    const count = fileInput && fileInput.files ? fileInput.files.length : 0;
    if (count === 0) {
      submitBtn.disabled = true;
      if (hint) {
        hint.textContent = '請至少選擇 1 張現場損壞舉證圖片（支援 jpg、png、gif、webp）';
        hint.className = 'text-xs text-red-700 mt-1.5';
      }
      return;
    }
    if (hint) {
      hint.textContent = `已選擇 ${count} 張舉證照片，可以送出檢查結果。`;
      hint.className = 'text-xs text-emerald-700 font-medium mt-1.5';
    }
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
  callAction('return', { returnReasons: reasons }, '退宿申請已退回，並已通知學生重新拍攝上傳照片。');
}

function handleOnsiteReqSubmit() {
  const note = document.getElementById('onsite-note-input').value.trim();
  toggleModal('modal-onsite-req', false);
  callAction('onsite-require', { note }, '已標記為「需現場檢查」，請至該生床位進行現場查驗。');
}

async function handleOnsiteResSubmit() {
  if (selectedHasDamage === null || isActionInProgress) return;

  const hasDamage = selectedHasDamage;
  const fileInput = document.getElementById('evid-photo-file');
  const submitBtn = document.getElementById('btn-submit-onsite');
  const evidPhotoUrls = [];

  if (hasDamage) {
    if (!fileInput || fileInput.files.length === 0) {
      alert('確認設備有人為損毀時，必須至少上傳 1 張舉證照片！');
      return;
    }
    isActionInProgress = true;
    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.textContent = '上傳照片中...';
    }
    try {
      for (const file of fileInput.files) {
        const formData = new FormData();
        formData.append('file', file);

        const uploadRes = await fetch(`${API_BASE}/upload`, {
          method: 'POST',
          body: formData
        });
        const uploadData = await uploadRes.json().catch(() => ({}));
        if (!uploadRes.ok) {
          showToast(`照片「${file.name}」上傳失敗：${uploadData.error || '未知錯誤'}`, 'error');
          return;
        }
        evidPhotoUrls.push(uploadData.url);
      }
    } catch (err) {
      showToast('上傳照片時發生網路錯誤', 'error');
      return;
    } finally {
      isActionInProgress = false;
      if (submitBtn) {
        submitBtn.textContent = '完成現場檢查';
        updateOnsiteSubmitState();
      }
    }
  }

  toggleModal('modal-onsite-res', false);
  await callAction(
    'onsite-result',
    { hasDamage, evidPhotoUrls },
    hasDamage
      ? '現場檢查結果已登錄（確認有人為損毀），狀態已轉為「待歸還鑰匙」。'
      : '現場檢查結果已登錄（無設備損壞），狀態已轉為「待歸還鑰匙」。'
  );
}

function handleReturnKeySubmit() {
  if (selectedIsKeyLost === null || isActionInProgress) return;
  const isKeyLost = selectedIsKeyLost;
  toggleModal('modal-return-key', false);
  callAction(
    'return-key',
    { isKeyLost },
    isKeyLost
      ? '退宿已核准結案（註記鑰匙遺失）！床位狀態已更新，且該生宿舍門禁權限已自動註銷。'
      : '退宿已核准結案！床位狀態已更新，且該生宿舍門禁權限已自動註銷。'
  );
}

function openLightboxFromButton(el) {
  const url = el?.dataset?.url;
  const caption = el?.dataset?.caption || '照片預覽';
  if (!isSafeImageUrl(url)) return;
  openLightbox(url, caption);
}

function openLightbox(url, caption) {
  if (!isSafeImageUrl(url)) return;
  const modal = document.getElementById('modal-lightbox');
  const img = document.getElementById('lightbox-img');
  const cap = document.getElementById('lightbox-caption');
  const rawLink = document.getElementById('lightbox-raw-link');
  if (!modal || !img) return;

  img.src = url;
  if (cap) cap.textContent = caption || '照片預覽';
  if (rawLink) rawLink.href = url;
  modal.classList.remove('hidden');
}

function closeLightbox(event) {
  if (event && event.target && event.target.id !== 'modal-lightbox') {
    return;
  }
  const modal = document.getElementById('modal-lightbox');
  if (modal) modal.classList.add('hidden');
}

document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') {
    closeLightbox();
  }
});

function formatDateTime(isoStr) {
  if (!isoStr) return '-';
  return isoStr.replace('T', ' ').substring(0, 19);
}
