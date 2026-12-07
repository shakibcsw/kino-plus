"use client";

import React from "react";
import {
  SeriesRatingsGraph as SharedSeriesRatingsGraph,
  getRatingColor,
  type SeriesRatingsGraphProps,
} from "@repo/ui/series-ratings-graph";

export { getRatingColor };

export default function SeriesRatingsGraph(
  props: SeriesRatingsGraphProps
): React.ReactElement {
  return <SharedSeriesRatingsGraph {...props} />;
}
