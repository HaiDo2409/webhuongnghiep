export type BenchmarkSort = 'NEAR' | 'ABOVE' | 'BELOW';
export const benchmarkSortOptions: { value: BenchmarkSort; label: string }[] = [
  { value: 'ABOVE', label: 'Điểm chuẩn cao → thấp' },
  { value: 'BELOW', label: 'Điểm chuẩn thấp → cao' },
  { value: 'NEAR', label: 'Thích hợp' },
];
export const benchmarkBand = (difference: number) => Math.abs(difference) <= 0.5 ? 'NEAR' : difference > 0 ? 'ABOVE' : 'BELOW';
