export type Permission = string;

export interface Role {
  id: number;
  name: string;
  description: string;
  permissions: Permission[];
}

export interface User {
  id: number;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone?: string;
  enabled: boolean;
  accountLocked: boolean;
  lastLoginAt?: string;
  roles: Role[];
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface TrendPoint {
  date: string;
  produced: number;
  rejected: number;
  planned: number;
}

export interface LineKpi {
  lineId: number;
  lineName: string;
  produced: number;
  rejected: number;
  defectRatePercentage: number;
}

export interface ShiftKpi {
  shiftCode: string;
  shiftName: string;
  produced: number;
  rejected: number;
  defectRatePercentage: number;
}

export interface DowntimeKpi {
  machineId: number;
  machineName: string;
  downtimeMinutes: number;
}

export interface DefectKpi {
  category: string;
  occurrences: number;
  rejectedQuantity: number;
}

export interface Dashboard {
  from: string;
  to: string;
  generatedAt: string;
  totalProduced: number;
  totalRejected: number;
  totalPlanned: number;
  targetAchievementPercentage: number;
  defectRatePercentage: number;
  rejectionPercentage: number;
  machineUtilizationPercentage: number;
  downtimePercentage: number;
  totalDowntimeMinutes: number;
  activeWorkOrders: number;
  inProgressWorkOrders: number;
  activeLines: number;
  totalMachines: number;
  machinesDown: number;
  openMaintenanceOrders: number;
  lowStockItems: number;
  pendingInspections: number;
  openCorrectiveActions: number;
  productionTrend: TrendPoint[];
  linePerformance: LineKpi[];
  shiftPerformance: ShiftKpi[];
  topDowntimeMachines: DowntimeKpi[];
  defectBreakdown: DefectKpi[];
  telemetrySimulated: boolean;
}

export interface LiveLine {
  lineId: number;
  code: string;
  name: string;
  status: string;
  currentWorkOrder?: string;
  producedToday: number;
  rejectedToday: number;
  targetQuantity: number;
  efficiencyPercentage: number;
  machineCount: number;
  runningMachines: number;
  simulated: boolean;
  updatedAt: string;
}

export interface WorkOrder {
  id: number;
  orderNumber: string;
  productId: number;
  productName: string;
  lineId: number;
  lineName: string;
  planCode?: string;
  plannedQuantity: number;
  completedQuantity: number;
  rejectedQuantity: number;
  remainingQuantity: number;
  completionPercentage: number;
  priority: string;
  status: string;
  plannedStart: string;
  plannedEnd: string;
  actualStart?: string;
  actualEnd?: string;
  supervisorName?: string;
  operatorName?: string;
  notes?: string;
}

export interface Product {
  id: number;
  code: string;
  name: string;
  category?: string;
  unit: string;
  standardCycleTimeSeconds?: number;
  active: boolean;
}

export interface ProductionLine {
  id: number;
  code: string;
  name: string;
  description?: string;
  capacityPerHour?: number;
  status: string;
}

export interface Machine {
  id: number;
  code: string;
  name: string;
  type: string;
  manufacturer?: string;
  model?: string;
  lineId?: number;
  lineName?: string;
  capacityPerHour?: number;
  status: string;
  availabilityTarget?: number;
  lastMaintenanceDate?: string;
  nextMaintenanceDate?: string;
}

export interface MaintenanceOrder {
  id: number;
  orderNumber: string;
  machineId: number;
  machineName: string;
  type: string;
  priority: string;
  status: string;
  assignedToName?: string;
  description: string;
  scheduledDate: string;
  startedAt?: string;
  completedAt?: string;
  downtimeMinutes?: number;
  cost?: number;
  resolution?: string;
  notes?: string;
}

export interface Inspection {
  id: number;
  inspectionNumber: string;
  workOrderId?: number;
  orderNumber?: string;
  productId: number;
  productName: string;
  inspectorName?: string;
  type: string;
  scheduledDate: string;
  inspectedAt?: string;
  status: string;
  sampleSize: number;
  rejectedQuantity?: number;
  defectCategory?: string;
  notes?: string;
  results?: Array<{
    id: number;
    parameterName: string;
    measuredValue: number;
    minValue?: number;
    maxValue?: number;
    passed: boolean;
    unit?: string;
  }>;
}

export interface Material {
  id: number;
  code: string;
  name: string;
  category: string;
  unit: string;
  quantityOnHand: number;
  reorderLevel: number;
  unitCost: number;
  supplierName?: string;
  storageLocation?: string;
  active: boolean;
  lowStock: boolean;
}

export interface InventoryTransaction {
  id: number;
  materialId: number;
  materialCode: string;
  materialName: string;
  unit: string;
  type: string;
  quantity: number;
  quantityBefore: number;
  quantityAfter: number;
  referenceType?: string;
  referenceId?: string;
  performedBy?: string;
  transactionTime: string;
  notes?: string;
}

export interface Employee {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  phone?: string;
  designation?: string;
  departmentName?: string;
  defaultShiftName?: string;
  username?: string;
  hireDate: string;
  status: string;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  type: string;
  severity: string;
  read: boolean;
  link?: string;
  createdAt: string;
}
