/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState, useEffect } from 'react';

export default function App() {
  const [isOn, setIsOn] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wakeup_state');
      return saved !== null ? JSON.parse(saved) : true;
    } catch {
      return true;
    }
  });

  useEffect(() => {
    try {
      localStorage.setItem('wakeup_state', JSON.stringify(isOn));
      if ((window as any).WakeUpBridge && typeof (window as any).WakeUpBridge.setServiceEnabled === 'function') {
        (window as any).WakeUpBridge.setServiceEnabled(isOn);
      }
    } catch (e) {
      console.log('WakeUpBridge simulation error:', e);
    }
  }, [isOn]);

  return (
    <div className="min-h-screen bg-white text-slate-900 flex flex-col items-center justify-center p-4">
      {/* Exactly one small round ON/OFF toggle button in the center, green when ON, grey when OFF, no other text or buttons */}
      <button
        onClick={() => setIsOn(!isOn)}
        className={`w-24 h-24 rounded-full shadow-lg transition-all duration-300 flex items-center justify-center cursor-pointer ${
          isOn 
            ? 'bg-emerald-500 hover:bg-emerald-600 shadow-emerald-500/30 ring-4 ring-emerald-200' 
            : 'bg-slate-300 hover:bg-slate-400 shadow-slate-300/30 ring-4 ring-slate-100'
        }`}
        aria-label="Toggle Wake Up Service"
      >
        <span className="text-white font-bold text-xs tracking-wider uppercase">
          {isOn ? 'ON' : 'OFF'}
        </span>
      </button>
    </div>
  );
}
