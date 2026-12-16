import React, { useState, useEffect, useRef, useCallback } from 'react';
import {
  View,
  Text,
  Modal,
  Pressable,
  Animated,
  Easing,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import {
  ExpoSpeechRecognitionModule,
  useSpeechRecognitionEvent,
} from 'expo-speech-recognition';
import { BrandColors } from '@/constants/theme';

export interface VoiceSearchModalProps {
  visible: boolean;
  onClose: () => void;
  onSpeechResult: (transcript: string) => void;
}

export function VoiceSearchModal({
  visible,
  onClose,
  onSpeechResult,
}: VoiceSearchModalProps) {
  const [transcript, setTranscript] = useState('');
  const [isListening, setIsListening] = useState(false);
  const [statusMessage, setStatusMessage] = useState('Listening... Speak now');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const isVisibleRef = useRef(visible);
  const hasSubmittedRef = useRef(false);
  const errorMessageRef = useRef<string | null>(null);
  const transcriptRef = useRef('');

  isVisibleRef.current = visible;
  errorMessageRef.current = errorMessage;
  transcriptRef.current = transcript;

  // Pulse animation for the glowing mic ring
  const pulseAnim1 = useRef(new Animated.Value(1)).current;
  const pulseAnim2 = useRef(new Animated.Value(1)).current;
  const opacityAnim = useRef(new Animated.Value(0.6)).current;

  const handleConfirmSearch = useCallback(
    (textToSearch: string) => {
      const clean = textToSearch.trim();
      if (!clean || hasSubmittedRef.current) return;
      hasSubmittedRef.current = true;
      onSpeechResult(clean);
      onClose();
    },
    [onSpeechResult, onClose]
  );

  const startRecognition = useCallback(async () => {
    hasSubmittedRef.current = false;
    setTranscript('');
    setErrorMessage(null);
    setStatusMessage('Initializing microphone...');

    try {
      if (!ExpoSpeechRecognitionModule.isRecognitionAvailable()) {
        setIsListening(false);
        setStatusMessage('Voice search unavailable');
        setErrorMessage('Speech recognition is not available on this device.');
        return;
      }

      const permission =
        await ExpoSpeechRecognitionModule.requestPermissionsAsync();
      if (!isVisibleRef.current) return;

      if (!permission.granted) {
        setIsListening(false);
        setStatusMessage('Microphone permission required');
        setErrorMessage(
          'Please allow microphone and speech recognition access to search by voice.'
        );
        return;
      }

      setStatusMessage('Listening... Speak now');
      ExpoSpeechRecognitionModule.start({
        lang: 'en-US',
        interimResults: true,
        continuous: false,
        maxAlternatives: 1,
      });
    } catch (err: unknown) {
      if (!isVisibleRef.current) return;
      setIsListening(false);
      setStatusMessage('Could not start voice search');
      setErrorMessage(
        err instanceof Error ? err.message : 'Tap the microphone to try again.'
      );
    }
  }, []);

  useSpeechRecognitionEvent('start', () => {
    if (!isVisibleRef.current) return;
    setIsListening(true);
    setErrorMessage(null);
    setStatusMessage('Listening... Speak now');
  });

  useSpeechRecognitionEvent('result', (event) => {
    if (!isVisibleRef.current) return;
    const spoken = event.results?.[0]?.transcript?.trim() ?? '';
    if (!spoken) return;

    setTranscript(spoken);
    if (event.isFinal) {
      handleConfirmSearch(spoken);
    }
  });

  useSpeechRecognitionEvent('error', (event) => {
    if (!isVisibleRef.current || event.error === 'aborted') return;
    setIsListening(false);

    switch (event.error) {
      case 'no-speech':
      case 'speech-timeout':
        setStatusMessage("Didn't catch that");
        setErrorMessage('Tap the microphone to try again.');
        break;
      case 'not-allowed':
      case 'service-not-allowed':
        setStatusMessage('Permission or service unavailable');
        setErrorMessage(
          event.message ||
            'Enable microphone permission and Google speech services.'
        );
        break;
      case 'network':
        setStatusMessage('Network error');
        setErrorMessage('Check your internet connection and try again.');
        break;
      default:
        setStatusMessage('Could not recognize speech');
        setErrorMessage(event.message || 'Tap the microphone to try again.');
        break;
    }
  });

  useSpeechRecognitionEvent('end', () => {
    setIsListening(false);
    if (
      isVisibleRef.current &&
      !hasSubmittedRef.current &&
      !transcriptRef.current.trim() &&
      !errorMessageRef.current
    ) {
      setStatusMessage('Tap mic to try again');
    }
  });

  useEffect(() => {
    if (!visible) {
      setTranscript('');
      setIsListening(false);
      setErrorMessage(null);
      setStatusMessage('Listening... Speak now');
      try {
        ExpoSpeechRecognitionModule.abort();
      } catch {}
      return;
    }

    // Start pulsating animations
    const pulseLoop = Animated.loop(
      Animated.parallel([
        Animated.sequence([
          Animated.timing(pulseAnim1, {
            toValue: 1.45,
            duration: 1200,
            easing: Easing.out(Easing.ease),
            useNativeDriver: true,
          }),
          Animated.timing(pulseAnim1, {
            toValue: 1,
            duration: 1200,
            easing: Easing.in(Easing.ease),
            useNativeDriver: true,
          }),
        ]),
        Animated.sequence([
          Animated.timing(pulseAnim2, {
            toValue: 1.8,
            duration: 1200,
            easing: Easing.out(Easing.ease),
            useNativeDriver: true,
          }),
          Animated.timing(pulseAnim2, {
            toValue: 1,
            duration: 1200,
            easing: Easing.in(Easing.ease),
            useNativeDriver: true,
          }),
        ]),
        Animated.sequence([
          Animated.timing(opacityAnim, {
            toValue: 0.15,
            duration: 1200,
            useNativeDriver: true,
          }),
          Animated.timing(opacityAnim, {
            toValue: 0.6,
            duration: 1200,
            useNativeDriver: true,
          }),
        ]),
      ])
    );
    pulseLoop.start();
    startRecognition();

    return () => {
      pulseLoop.stop();
      try {
        ExpoSpeechRecognitionModule.abort();
      } catch {}
    };
  }, [visible, pulseAnim1, pulseAnim2, opacityAnim, startRecognition]);

  const handleMicPress = () => {
    if (isListening) {
      try {
        ExpoSpeechRecognitionModule.stop();
      } catch {}
    } else {
      startRecognition();
    }
  };

  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      onRequestClose={onClose}
    >
      <View className="flex-1 justify-end bg-black/75">
        <Pressable className="flex-1" onPress={onClose} />

        <View className="rounded-t-[32px] bg-[#16181e] border-t border-white/10 px-6 pt-3 pb-8 shadow-2xl items-center">
          {/* Top handle bar */}
          <View className="mb-5 h-1.5 w-12 rounded-full bg-white/20" />

          {/* Close button */}
          <Pressable
            onPress={onClose}
            hitSlop={12}
            className="absolute right-5 top-5 w-9 h-9 rounded-full bg-white/10 items-center justify-center active:opacity-75"
          >
            <Ionicons name="close" size={20} color="#ffffff" />
          </Pressable>

          {/* Pulsing Animated Mic Centerpiece */}
          <View className="h-44 w-44 items-center justify-center my-2">
            {isListening && (
              <>
                <Animated.View
                  pointerEvents="none"
                  style={{
                    position: 'absolute',
                    width: 110,
                    height: 110,
                    borderRadius: 55,
                    backgroundColor: BrandColors.primary,
                    opacity: opacityAnim,
                    transform: [{ scale: pulseAnim2 }],
                  }}
                />

                <Animated.View
                  pointerEvents="none"
                  style={{
                    position: 'absolute',
                    width: 95,
                    height: 95,
                    borderRadius: 47.5,
                    backgroundColor: BrandColors.primary,
                    opacity: 0.35,
                    transform: [{ scale: pulseAnim1 }],
                  }}
                />
              </>
            )}

            {/* Core mic button */}
            <Pressable
              onPress={handleMicPress}
              accessibilityRole="button"
              accessibilityLabel={
                isListening ? 'Stop voice recognition' : 'Start voice recognition'
              }
              className="w-20 h-20 rounded-full items-center justify-center shadow-lg active:opacity-85"
              style={{
                backgroundColor: isListening ? BrandColors.primary : '#262933',
                elevation: 10,
              }}
            >
              <Ionicons name="mic" size={38} color="#ffffff" />
            </Pressable>
          </View>

          {/* Status Label */}
          <Text className="text-[20px] font-extrabold text-white text-center tracking-tight">
            {transcript ? `"${transcript}"` : statusMessage}
          </Text>

          <Text className="mt-1.5 text-[13px] text-[#8a91a0] text-center max-w-[290px]">
            {transcript
              ? 'Transcribing your voice in real-time...'
              : errorMessage || 'Say a movie title, TV show, or genre to search'}
          </Text>

          {/* If transcript exists, action button to search immediately */}
          {transcript.trim().length > 0 && (
            <Pressable
              onPress={() => handleConfirmSearch(transcript)}
              className="mt-5 h-12 w-full max-w-[320px] rounded-full bg-[#f2545b] items-center justify-center flex-row active:opacity-90 shadow-md"
            >
              <Ionicons name="search" size={18} color="#ffffff" />
              <Text className="ml-2 text-[15px] font-bold text-white">
                Search for &quot;{transcript}&quot;
              </Text>
            </Pressable>
          )}
        </View>
      </View>
    </Modal>
  );
}
