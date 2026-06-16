import { useEffect, useState } from "react";
import type { Observer, Subject } from "@/lib/observer";

export function useAlarmSubscription<T>(subject: Subject<T>, initial?: T): T | undefined {
  const [data, setData] = useState<T | undefined>(initial);

  useEffect(() => {
    const observer: Observer<T> = {
      update(next: T): void {
        setData(next);
      },
    };

    subject.attach(observer);

    return () => {
      subject.detach(observer);
    };
  }, [subject]);

  return data;
}
