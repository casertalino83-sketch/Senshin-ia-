import { SpeechRecognition } from '@capacitor-community/speech-recognition';

// Expose the native Android speech recognizer to the existing Senshin IA interface.
window.SenshinNativeSpeech = SpeechRecognition;
