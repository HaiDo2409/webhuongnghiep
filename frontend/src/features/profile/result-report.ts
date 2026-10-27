import type { QuizResult } from '@/services/guidance';
import { HOLLAND_LABELS } from '@/pages/trac-nghiem/data/questions';
import { MI_LABELS } from '@/pages/trac-nghiem/data/mi-questions';

export const reportSections = { summary: 'Nhóm nổi bật', chart: 'Biểu đồ mạng nhện', scores: 'Bảng điểm từng nhóm', reflection: 'Hướng dẫn đọc kết quả' };
export type ReportSection = keyof typeof reportSections;
export const dimensionName = (code: string) => ({ ...HOLLAND_LABELS, ...MI_LABELS } as Record<string, { name: string }>)[code]?.name ?? code;
export const reportExplanation = (type: string) => type === 'HOLLAND'
  ? 'Holland mô tả sở thích tại thời điểm làm bài. Hãy cùng cha mẹ chọn một hoạt động hoặc tìm hiểu một nghề liên quan để trải nghiệm. Kết quả không giới hạn lựa chọn và không dự báo trúng tuyển.'
  : 'Đa trí tuệ là gợi ý tự khám phá trải nghiệm và cách học, không phải thang đo chẩn đoán năng lực hay căn cứ chọn ngành. Hãy thử một cách học mới và ghi lại cảm nhận của mình.';

// The preview and downloaded PDF share these A4 pages. Canvas keeps Vietnamese glyphs intact.
export async function renderReport(results: QuizResult[], name: string, sections: ReportSection[]) {
  await document.fonts.ready;
  const pages: HTMLCanvasElement[] = [];
  for (const result of results) {
    let canvas!: HTMLCanvasElement, ctx!: CanvasRenderingContext2D, y = 0;
    function newPage() {
      canvas = document.createElement('canvas'); canvas.width = 1190; canvas.height = 1684;
      const context = canvas.getContext('2d'); if (!context) throw new Error('Không tạo được trang PDF.'); ctx = context;
      ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, canvas.width, canvas.height); ctx.fillStyle = '#153b56'; y = 90;
      ctx.font = 'bold 24px Arial'; ctx.fillText('BẢN ĐỒ HƯỚNG NGHIỆP · KẾT QUẢ CỦA EM', 80, y); y += 65;
      ctx.font = '20px Arial'; ctx.fillStyle = '#60798a'; ctx.fillText(`Trang ${pages.length + 1} · Kết quả riêng tư, chỉ chia sẻ khi em muốn`, 80, 1620); ctx.fillStyle = '#153b56';
      pages.push(canvas);
    }
    function text(value: string, size = 25, bold = false) {
      ctx.font = `${bold ? 'bold ' : ''}${size}px Arial`;
      const words = value.split(/\s+/); let line = '';
      function flush() { if (y > 1510) { newPage(); ctx.font = `${bold ? 'bold ' : ''}${size}px Arial`; } ctx.fillText(line, 80, y); y += size * 1.55; }
      for (const word of words) { const next = line ? `${line} ${word}` : word; if (ctx.measureText(next).width > 1010 && line) { flush(); line = word; } else line = next; }
      if (line) flush(); y += 12;
    }
    newPage();
    text(name || 'Học sinh', 36, true); text(result.title, 30, true);
    text(`Ngày làm: ${new Date(result.createdAt).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })} · Phiên bản ${result.version}`, 22);
    if (sections.includes('summary')) { text('Nhóm nổi bật', 28, true); text(result.topCodes.map(dimensionName).join(' · ')); }
    if (sections.includes('chart')) {
      if (y + 500 > 1510) newPage();
      const entries = Object.entries(result.normalizedScores), cx = 595, cy = y + 225, radius = 155;
      const point = (i: number, r: number) => [cx + Math.sin(i * Math.PI * 2 / entries.length) * r, cy - Math.cos(i * Math.PI * 2 / entries.length) * r];
      for (let step = 1; step <= 4; step++) { ctx.beginPath(); entries.forEach((_, i) => { const [x, v] = point(i, radius * step / 4); if (!i) ctx.moveTo(x, v); else ctx.lineTo(x, v); }); ctx.closePath(); ctx.strokeStyle = '#c9dce3'; ctx.stroke(); }
      ctx.beginPath(); entries.forEach(([, score], i) => { const [x, v] = point(i, radius * Math.max(0, Math.min(100, score)) / 100); if (!i) ctx.moveTo(x, v); else ctx.lineTo(x, v); }); ctx.closePath(); ctx.fillStyle = '#d9f1eb'; ctx.fill(); ctx.strokeStyle = '#168575'; ctx.lineWidth = 3; ctx.stroke(); ctx.lineWidth = 1;
      entries.forEach(([code], i) => { const [x, v] = point(i, radius + 65); ctx.font = '18px Arial'; ctx.fillStyle = '#153b56'; ctx.textAlign = 'center'; ctx.fillText(dimensionName(code), x, v); }); ctx.textAlign = 'left'; y += 475; text('Điểm chuẩn hóa trên thang 0–100.', 21);
    }
    if (sections.includes('scores')) { text('Điểm từng nhóm', 28, true); for (const [code, value] of Object.entries(result.normalizedScores)) text(`${dimensionName(code)}: ${value.toFixed(1)}/100 · Điểm gốc: ${result.scores[code] ?? '—'}`, 23); }
    if (sections.includes('reflection')) { text('Cùng đọc kết quả', 28, true); text(reportExplanation(result.type), 23); }
  }
  return pages;
}
export async function downloadReport(pages: HTMLCanvasElement[]) {
  if (!pages.length) throw new Error('Chọn ít nhất một kết quả.');
  const { jsPDF } = await import('jspdf');
  const pdf = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4', compress: true });
  pages.forEach((page, i) => { if (i) pdf.addPage(); pdf.addImage(page.toDataURL('image/jpeg', 0.94), 'JPEG', 0, 0, 210, 297); });
  pdf.save('ket-qua-huong-nghiep.pdf');
}
