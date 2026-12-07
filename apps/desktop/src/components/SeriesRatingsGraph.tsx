import React from "react";
import { SeriesRatingsGraph as SharedSeriesRatingsGraph } from "@repo/ui/series-ratings-graph";
import { SeriesRatingsGraphData } from "../types";

interface SeriesRatingsGraphProps {
  data: SeriesRatingsGraphData;
  onSelectEpisode?: (season: number, episode: number) => void;
}

export default function SeriesRatingsGraph(
  props: SeriesRatingsGraphProps
): React.ReactElement {
  const GraphComponent =
    SharedSeriesRatingsGraph as unknown as React.ComponentType<SeriesRatingsGraphProps>;
  return <GraphComponent {...props} />;
}
