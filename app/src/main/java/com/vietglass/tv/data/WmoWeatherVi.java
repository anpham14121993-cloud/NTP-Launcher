package com.vietglass.tv.data;

/**
 * Bảng mã trạng thái thời tiết WMO sang tiếng Việt tự nhiên & loại biểu tượng Canvas.
 */
public final class WmoWeatherVi {
    public enum IconType {
        CLEAR_DAY,
        CLEAR_NIGHT,
        PARTLY_CLOUDY_DAY,
        PARTLY_CLOUDY_NIGHT,
        CLOUDY,
        FOG,
        DRIZZLE,
        RAIN,
        HEAVY_RAIN,
        THUNDERSTORM,
        SNOW
    }

    private WmoWeatherVi() {
    }

    public static String describe(int code) {
        switch (code) {
            case 0:
                return "Trời quang";
            case 1:
                return "Ít mây";
            case 2:
                return "Có mây";
            case 3:
                return "Nhiều mây";
            case 45:
            case 48:
                return "Sương mù";
            case 51:
                return "Mưa phùn nhẹ";
            case 53:
                return "Mưa phùn vừa";
            case 55:
                return "Mưa phùn dày";
            case 56:
            case 57:
                return "Mưa phùn lạnh";
            case 61:
                return "Mưa nhẹ";
            case 63:
                return "Mưa vừa";
            case 65:
                return "Mưa to";
            case 66:
            case 67:
                return "Mưa lạnh";
            case 71:
                return "Tuyết nhẹ";
            case 73:
                return "Tuyết vừa";
            case 75:
            case 77:
                return "Tuyết dày";
            case 80:
                return "Mưa rào nhẹ";
            case 81:
                return "Mưa rào";
            case 82:
                return "Mưa rào rất to";
            case 85:
            case 86:
                return "Mưa tuyết";
            case 95:
                return "Dông có sấm sét";
            case 96:
            case 99:
                return "Dông kèm mưa đá";
            default:
                return "Thời tiết ổn định";
        }
    }

    public static IconType iconFor(int code, boolean isDay) {
        if (code == 0) {
            return isDay ? IconType.CLEAR_DAY : IconType.CLEAR_NIGHT;
        }
        if (code == 1 || code == 2) {
            return isDay ? IconType.PARTLY_CLOUDY_DAY : IconType.PARTLY_CLOUDY_NIGHT;
        }
        if (code == 3) {
            return IconType.CLOUDY;
        }
        if (code == 45 || code == 48) {
            return IconType.FOG;
        }
        if (code >= 51 && code <= 57) {
            return IconType.DRIZZLE;
        }
        if (code == 61 || code == 63 || code == 66 || code == 80 || code == 81) {
            return IconType.RAIN;
        }
        if (code == 65 || code == 67 || code == 82) {
            return IconType.HEAVY_RAIN;
        }
        if (code >= 71 && code <= 77 || code == 85 || code == 86) {
            return IconType.SNOW;
        }
        if (code >= 95) {
            return IconType.THUNDERSTORM;
        }
        return isDay ? IconType.PARTLY_CLOUDY_DAY : IconType.PARTLY_CLOUDY_NIGHT;
    }

    public static boolean isRainy(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95;
    }
}
