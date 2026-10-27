export const educationLevels = {
  PRIMARY: 'Tiểu học',
  LOWER_SECONDARY: 'THCS',
  UPPER_SECONDARY: 'THPT',
  OTHER: 'Khác',
} as const;
export type EducationLevel = keyof typeof educationLevels | '';
export function educationLabel(value: string | undefined) {
  return educationLevels[value as keyof typeof educationLevels] ?? 'Chưa chọn cấp học';
}
