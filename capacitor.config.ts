import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.rider.liftwake',
  appName: 'RIDER Lift Wake',
  webDir: 'dist',
  server: {
    androidScheme: 'https'
  }
};

export default config;
