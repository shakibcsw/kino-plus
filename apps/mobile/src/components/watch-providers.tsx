import React, { useState, useEffect, useRef } from 'react';
import {
  View,
  Text,
  Pressable,
  ScrollView,
  Linking,
  Animated,
} from 'react-native';
import { Image as ExpoImage } from 'expo-image';
import { Ionicons } from '@expo/vector-icons';
import {
  getWatchProviders,
  WatchProvidersResponse,
  WatchProviderItem,
} from '@/services/movies';

interface WatchProvidersProps {
  mediaId: string | number;
  mediaType: 'movie' | 'tv';
}

function WatchProvidersSkeleton() {
  const pulseAnim = useRef(new Animated.Value(0.35)).current;

  useEffect(() => {
    const anim = Animated.loop(
      Animated.sequence([
        Animated.timing(pulseAnim, {
          toValue: 0.7,
          duration: 800,
          useNativeDriver: true,
        }),
        Animated.timing(pulseAnim, {
          toValue: 0.35,
          duration: 800,
          useNativeDriver: true,
        }),
      ])
    );
    anim.start();
    return () => anim.stop();
  }, [pulseAnim]);

  return (
    <View className="px-4 mb-5">
      <Animated.View
        style={{
          width: 112,
          height: 14,
          borderRadius: 5,
          backgroundColor: '#1c1f26',
          opacity: pulseAnim,
          marginBottom: 12,
        }}
      />

      <View className="flex-row gap-2.5">
        {[0, 1, 2, 3].map((idx) => (
          <Animated.View
            key={idx}
            style={{
              width: 92,
              height: 86,
              borderRadius: 16,
              backgroundColor: '#15161c',
              opacity: pulseAnim,
            }}
          />
        ))}
      </View>
    </View>
  );
}

export function WatchProviders({
  mediaId,
  mediaType,
}: WatchProvidersProps) {
  const [data, setData] = useState<WatchProvidersResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setIsLoading(true);
    getWatchProviders(mediaId, mediaType)
      .then((res) => {
        if (!active) return;
        setData(res);
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [mediaId, mediaType]);

  const handleOpenLink = async (url?: string) => {
    const target = url || data?.link;
    if (target) {
      try {
        await Linking.openURL(target);
      } catch (err) {
        console.warn('Cannot open url:', err);
      }
    }
  };

  if (isLoading) {
    return <WatchProvidersSkeleton />;
  }

  const streaming = data?.streaming || [];
  const stores = data?.stores || [];
  const hasAny = streaming.length > 0 || stores.length > 0;

  if (!hasAny) {
    return null;
  }

  const renderBadge = (item: WatchProviderItem) => {
    const categoryLabel =
      item.category === 'stream'
        ? 'Stream'
        : item.category === 'rent'
        ? 'Rent'
        : 'Buy';

    return (
      <Pressable
        key={`${item.id}-${item.category}`}
        onPress={() => handleOpenLink()}
        className="items-center bg-[#15161c] p-2.5 rounded-2xl active:opacity-75 mr-2.5 shadow-sm"
        style={{ width: 92 }}
      >
        <View className="w-11 h-11 rounded-xl overflow-hidden bg-black/60 mb-1.5">
          {item.logo ? (
            <ExpoImage
              source={{ uri: item.logo }}
              style={{ width: '100%', height: '100%' }}
              contentFit="cover"
            />
          ) : (
            <View className="flex-1 items-center justify-center bg-zinc-800">
              <Text className="text-white text-[10px] font-bold">
                {item.name.slice(0, 2).toUpperCase()}
              </Text>
            </View>
          )}
        </View>
        <Text
          className="text-white text-[11px] font-semibold text-center"
          numberOfLines={1}
        >
          {item.name}
        </Text>
        <Text
          className="text-[#8c93a4] text-[9px] text-center mt-0.5"
          numberOfLines={1}
        >
          {categoryLabel}
        </Text>
      </Pressable>
    );
  };

  return (
    <View className="px-4 mb-5">
      {/* Header */}
      <View className="flex-row items-center justify-between mb-3">
        <View className="flex-row items-center gap-2">
          <Text className="text-white text-[14px] font-bold tracking-tight">
            Where to Watch
          </Text>
          {streaming.length > 0 && (
            <View className="bg-white/[0.06] px-1.5 py-0.5 rounded-md border border-white/[0.08]">
              <Text className="text-[#8c93a4] text-[10px] font-medium">
                {streaming.length} {streaming.length === 1 ? 'stream' : 'streams'}
              </Text>
            </View>
          )}
        </View>

        {data?.link && (
          <Pressable
            onPress={() => handleOpenLink()}
            hitSlop={8}
            className="flex-row items-center gap-1 active:opacity-70"
          >
            <Text className="text-[#8c93a4] text-[11px]">JustWatch</Text>
            <Ionicons name="open-outline" size={12} color="#8c93a4" />
          </Pressable>
        )}
      </View>

      {/* Stream Row */}
      {streaming.length > 0 && (
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={{ paddingVertical: 2 }}
        >
          {streaming.map(renderBadge)}
        </ScrollView>
      )}

      {/* Stores Row (if no streaming or few streams) */}
      {streaming.length === 0 && stores.length > 0 && (
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={{ paddingVertical: 2 }}
        >
          {stores.slice(0, 8).map(renderBadge)}
        </ScrollView>
      )}
    </View>
  );
}
