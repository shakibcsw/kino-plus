"use client";

import React from "react";
import {
  SeasonTabsList as SharedSeasonTabsList,
  type SeasonTabsListProps,
} from "@repo/ui/season-tabs-list";

export default function SeasonTabsList(
  props: SeasonTabsListProps
): React.ReactElement | null {
  return <SharedSeasonTabsList {...props} />;
}
