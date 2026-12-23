export function queueFiles(current, files) {
  const entries = [...current];
  const errors = [];
  for (const file of files) {
    if (!/\.(jpe?g|png|webp|gif|pdf)$/i.test(file.name) || !file.size || file.size > 20 * 1024 * 1024) {
      errors.push(file.name);
      continue;
    }
    const key = JSON.stringify([file.name, file.size, file.lastModified]);
    if (!entries.some(item => item.key === key)) {
      entries.push({ key, file, type: /\.pdf$/i.test(file.name) ? 'HOADON' : 'HINHANH' });
    }
  }
  return { entries, errors };
}

// Leave room for multipart headers under Spring's 25 MB request limit.
function groupFiles(entries) {
  const groups = [];
  let size = 0;
  for (const entry of entries) {
    if (!groups.length || size + entry.file.size > 24 * 1024 * 1024 || groups.at(-1).length >= 50) {
      groups.push([]);
      size = 0;
    }
    groups.at(-1).push(entry);
    size += entry.file.size;
  }
  return groups;
}

export async function uploadBatch(entries, fields, upload) {
  const failed = [];
  const unknown = 'Chưa xác nhận được tệp đã lưu. Hãy kiểm tra minh chứng trước khi gửi lại.';
  for (const group of groupFiles(entries)) {
    const form = new FormData();
    for (const entry of group) form.append('files', entry.file);
    form.append('loaitailieu', group.map(entry => entry.type).join(','));
    for (const [key, value] of Object.entries(fields)) {
      if (value != null && String(value).trim()) form.append(key, String(value).trim());
    }
    try {
      const results = await upload(form);
      for (const [index, entry] of group.entries()) {
        const result = results?.[index];
        if (result?.index !== index || result.saved !== true) {
          failed.push({ ...entry, error: result?.error || unknown });
        }
      }
    } catch (error) {
      for (const entry of group) {
        failed.push({ ...entry, error: error?.response?.data?.message || unknown });
      }
    }
  }
  return failed;
}
