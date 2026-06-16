import { BaseSubject } from "./subject";
import type { AlarmEventData, DashboardUpdateData, PinStatusData } from "./alarm.types";

export class AlarmSubject extends BaseSubject<AlarmEventData> {
  private static instance: AlarmSubject;
  private latest: AlarmEventData | null = null;

  static getInstance(): AlarmSubject {
    if (!AlarmSubject.instance) {
      AlarmSubject.instance = new AlarmSubject();
    }
    return AlarmSubject.instance;
  }

  getLatest(): AlarmEventData | null {
    return this.latest;
  }

  notifyAlarm(data: AlarmEventData): void {
    this.latest = data;
    this.notify(data);
  }
}

export class DashboardSubject extends BaseSubject<DashboardUpdateData> {
  private static instance: DashboardSubject;
  private latest: DashboardUpdateData | null = null;

  static getInstance(): DashboardSubject {
    if (!DashboardSubject.instance) {
      DashboardSubject.instance = new DashboardSubject();
    }
    return DashboardSubject.instance;
  }

  getLatest(): DashboardUpdateData | null {
    return this.latest;
  }

  notifyDashboard(data: DashboardUpdateData): void {
    this.latest = data;
    this.notify(data);
  }
}

export class PinStatusSubject extends BaseSubject<PinStatusData> {
  private static instance: PinStatusSubject;
  private latest: PinStatusData | null = null;

  static getInstance(): PinStatusSubject {
    if (!PinStatusSubject.instance) {
      PinStatusSubject.instance = new PinStatusSubject();
    }
    return PinStatusSubject.instance;
  }

  getLatest(): PinStatusData | null {
    return this.latest;
  }

  notifyPinStatus(data: PinStatusData): void {
    this.latest = data;
    this.notify(data);
  }
}
