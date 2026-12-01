package com.smartslot.ui.dashboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Dashboard presentation data supplied by controllers/services. Immutable snapshot.
 */
public final class DashboardViewModel {

  public static final class Kpi {
    private final String title;
    private final String value;
    private final String subtitle;

    public Kpi(String title, String value, String subtitle) {
      this.title = Objects.requireNonNull(title, "title");
      this.value = Objects.requireNonNull(value, "value");
      this.subtitle = subtitle == null ? "" : subtitle;
    }

    public String getTitle() {
      return title;
    }

    public String getValue() {
      return value;
    }

    public String getSubtitle() {
      return subtitle;
    }
  }

  public static final class WeeklyDemandRow {
    private final String batchCode;
    private final int periods;

    public WeeklyDemandRow(String batchCode, int periods) {
      this.batchCode = Objects.requireNonNull(batchCode, "batchCode");
      this.periods = periods;
    }

    public String getBatchCode() {
      return batchCode;
    }

    public int getPeriods() {
      return periods;
    }
  }

  private final List<Kpi> kpis;
  private final String termName;
  private final String termStatusLabel;
  private final String endedTermWarning;
  private final List<WeeklyDemandRow> weeklyDemand;
  private final String systemStatusText;
  private final boolean databaseHealthy;

  public DashboardViewModel(
      List<Kpi> kpis,
      String termName,
      String termStatusLabel,
      String endedTermWarning,
      List<WeeklyDemandRow> weeklyDemand,
      String systemStatusText,
      boolean databaseHealthy) {
    this.kpis = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(kpis, "kpis")));
    this.termName = termName == null ? "—" : termName;
    this.termStatusLabel = termStatusLabel == null ? "" : termStatusLabel;
    this.endedTermWarning = endedTermWarning;
    this.weeklyDemand =
        Collections.unmodifiableList(
            new ArrayList<>(Objects.requireNonNull(weeklyDemand, "weeklyDemand")));
    this.systemStatusText = systemStatusText == null ? "" : systemStatusText;
    this.databaseHealthy = databaseHealthy;
  }

  public List<Kpi> getKpis() {
    return kpis;
  }

  public String getTermName() {
    return termName;
  }

  public String getTermStatusLabel() {
    return termStatusLabel;
  }

  public String getEndedTermWarning() {
    return endedTermWarning;
  }

  public List<WeeklyDemandRow> getWeeklyDemand() {
    return weeklyDemand;
  }

  public String getSystemStatusText() {
    return systemStatusText;
  }

  public boolean isDatabaseHealthy() {
    return databaseHealthy;
  }
}