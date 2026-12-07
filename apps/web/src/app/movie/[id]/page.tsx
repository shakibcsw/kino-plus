"use client";

import { use } from "react";
import MediaDetailsPageClient from "../../../components/MediaDetailsPageClient";

interface PageProps {
  params: Promise<{ id: string }>;
}

export default function MovieDetailsPage({ params }: PageProps) {
  const { id } = use(params);
  return <MediaDetailsPageClient mediaId={id} mediaType="movie" />;
}
