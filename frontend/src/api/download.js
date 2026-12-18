import http from './http'

export async function downloadFile(url, filename) {
  const blob = await http.get(url, { responseType: 'blob' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  setTimeout(() => URL.revokeObjectURL(link.href), 3000)
}

export async function fetchObjectUrl(url) {
  const blob = await http.get(url, { responseType: 'blob' })
  return URL.createObjectURL(blob)
}
