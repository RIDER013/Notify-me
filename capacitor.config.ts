import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.wakeup.app',
  appName: 'Wake Up',
  webDir: 'dist',
  server: {
    androidScheme: 'https'
  }
};

export default config;
