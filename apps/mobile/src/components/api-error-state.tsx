import React from 'react';
import { View, Text, Pressable } from 'react-native';
import { Ionicons } from '@expo/vector-icons';

export interface ApiErrorStateProps {
  title?: string;
  message: string;
  buttonLabel?: string;
  onRetry: () => void;
  bottomPadding?: number;
}

/**
 * Shared error & retry state for mobile browse screens when API calls fail.
 */
export function ApiErrorState({
  title = 'Internal Server Error',
  message,
  buttonLabel = 'Retry Connection',
  onRetry,
  bottomPadding = 40,
}: ApiErrorStateProps) {
  return (
    <View
      style={{
        flex: 1,
        width: '100%',
        alignItems: 'center',
        justifyContent: 'center',
        paddingTop: 40,
        paddingBottom: bottomPadding,
        paddingHorizontal: 24,
      }}
    >
      <View
        style={{
          width: 80,
          height: 80,
          borderRadius: 40,
          alignItems: 'center',
          justifyContent: 'center',
          backgroundColor: 'rgba(242, 84, 91, 0.12)',
          borderWidth: 1,
          borderColor: 'rgba(242, 84, 91, 0.3)',
          marginBottom: 16,
        }}
      >
        <Ionicons name="cloud-offline-outline" size={40} color="#f2545b" />
      </View>

      <Text
        style={{
          fontSize: 20,
          fontWeight: '800',
          color: '#ffffff',
          letterSpacing: -0.4,
          textAlign: 'center',
          includeFontPadding: false,
          marginBottom: 8,
        }}
      >
        {title}
      </Text>

      <Text
        style={{
          fontSize: 14,
          color: '#8a91a0',
          textAlign: 'center',
          maxWidth: 310,
          lineHeight: 21,
          includeFontPadding: false,
          marginBottom: 24,
        }}
      >
        {message}
      </Text>

      <Pressable
        accessibilityRole="button"
        accessibilityLabel={buttonLabel}
        onPress={onRetry}
        className="self-center rounded-full bg-[#f2545b] px-6 min-h-[46px] items-center justify-center active:opacity-85 active:scale-[0.98]"
        style={{
          elevation: 6,
          shadowColor: '#f2545b',
          shadowOffset: { width: 0, height: 4 },
          shadowOpacity: 0.35,
          shadowRadius: 8,
        }}
      >
        <View className="flex-row items-center justify-center gap-2">
          <Ionicons name="refresh" size={17} color="#ffffff" />
          <Text
            numberOfLines={1}
            style={{
              fontSize: 14,
              fontWeight: '700',
              color: '#ffffff',
              lineHeight: 18,
              includeFontPadding: false,
              textAlignVertical: 'center',
            }}
          >
            {buttonLabel}
          </Text>
        </View>
      </Pressable>
    </View>
  );
}
