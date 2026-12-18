import { ElMessage } from 'element-plus'

export async function copyText(text, tip = '已复制到剪贴板') {
  if (!text) return
  try {
    await navigator.clipboard.writeText(text)
  } catch {
    const ta = document.createElement('textarea')
    ta.value = text
    ta.style.position = 'fixed'
    ta.style.opacity = '0'
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    document.body.removeChild(ta)
  }
  ElMessage.success(tip)
}

export const shortHash = (h, head = 8, tail = 8) => {
  if (!h) return '-'
  return h.length <= head + tail + 3 ? h : `${h.slice(0, head)}…${h.slice(-tail)}`
}

export const statusType = (s) =>
  ({ pending: 'warning', approved: 'success', rejected: 'danger', revoked: 'info' })[s] || 'info'

export const statusText = (s) =>
  ({ pending: '待审核', approved: '已生效', rejected: '已驳回', revoked: '已撤销' })[s] || s || '-'

export const methodText = (m) =>
  ({ CERT_NO: '证书编号', QR: '扫码校验', CHAIN_HASH: '链上哈希', FILE_HASH: '文件哈希' })[m] || m

export const resultText = (r) =>
  ({ VALID: '校验通过', INVALID: '校验不通过', NOT_FOUND: '未找到存证' })[r] || r

export const resultType = (r) =>
  ({ VALID: 'success', INVALID: 'danger', NOT_FOUND: 'info' })[r] || 'info'

export async function sha256HexOfFile(file) {
  const buffer = await file.arrayBuffer()
  const digest = await crypto.subtle.digest('SHA-256', buffer)
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('')
}

export const bytesText = (n) => {
  if (n === undefined || n === null) return '-'
  if (n < 1024) return n + ' B'
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB'
  return (n / 1024 / 1024).toFixed(2) + ' MB'
}
