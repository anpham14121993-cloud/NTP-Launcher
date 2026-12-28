package com.vietglass.tv.data;

/**
 * Danh sách dựng sẵn 63 tỉnh / thành phố Việt Nam để chọn nhanh bằng D-pad remote TV.
 */
public final class VietnamProvinces {
    public static final class Province {
        public final String name;
        public final double lat;
        public final double lon;

        public Province(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    public static final Province DEFAULT = new Province("Hà Nội", 21.0285, 105.8542);

    public static final Province[] ALL = new Province[]{
        DEFAULT,
        new Province("TP. Hồ Chí Minh", 10.8231, 106.6297),
        new Province("Đà Nẵng", 16.0544, 108.2022),
        new Province("Hải Phòng", 20.8449, 106.6881),
        new Province("Cần Thơ", 10.0452, 105.7469),
        new Province("An Giang", 10.5216, 105.1259),
        new Province("Bà Rịa - Vũng Tàu", 10.4114, 107.1362),
        new Province("Bắc Giang", 21.2731, 106.1946),
        new Province("Bắc Kạn", 22.1470, 105.8348),
        new Province("Bạc Liêu", 9.2941, 105.7216),
        new Province("Bắc Ninh", 21.1861, 106.0763),
        new Province("Bến Tre", 10.2434, 106.3756),
        new Province("Bình Định", 13.7820, 109.2197),
        new Province("Bình Dương", 11.1667, 106.6667),
        new Province("Bình Phước", 11.7512, 106.7235),
        new Province("Bình Thuận", 10.9289, 108.1021),
        new Province("Cà Mau", 9.1768, 105.1524),
        new Province("Cao Bằng", 22.6666, 106.2522),
        new Province("Đắk Lắk", 12.6667, 108.0500),
        new Province("Đắk Nông", 12.0033, 107.6907),
        new Province("Điện Biên", 21.3860, 103.0230),
        new Province("Đồng Nai", 10.9574, 106.8427),
        new Province("Đồng Tháp", 10.4569, 105.6311),
        new Province("Gia Lai", 13.9833, 108.0000),
        new Province("Hà Giang", 22.8233, 104.9836),
        new Province("Hà Nam", 20.5411, 105.9139),
        new Province("Hà Tĩnh", 18.3428, 105.9057),
        new Province("Hải Dương", 20.9373, 106.3146),
        new Province("Hậu Giang", 9.7845, 105.4701),
        new Province("Hòa Bình", 20.8172, 105.3376),
        new Province("Hưng Yên", 20.6464, 106.0511),
        new Province("Khánh Hòa (Nha Trang)", 12.2388, 109.1967),
        new Province("Kiên Giang", 10.0125, 105.0809),
        new Province("Kon Tum", 14.3497, 108.0005),
        new Province("Lai Châu", 22.3964, 103.4582),
        new Province("Lâm Đồng (Đà Lạt)", 11.9404, 108.4583),
        new Province("Lạng Sơn", 21.8537, 106.7615),
        new Province("Lào Cai", 22.4856, 103.9707),
        new Province("Long An", 10.5359, 106.4137),
        new Province("Nam Định", 20.4388, 106.1621),
        new Province("Nghệ An", 18.6796, 105.6813),
        new Province("Ninh Bình", 20.2506, 105.9745),
        new Province("Ninh Thuận", 11.5643, 108.9886),
        new Province("Phú Thọ", 21.3227, 105.4020),
        new Province("Phú Yên", 13.0882, 109.0929),
        new Province("Quảng Bình", 17.4689, 106.6223),
        new Province("Quảng Nam", 15.5736, 108.4740),
        new Province("Quảng Ngãi", 15.1214, 108.8044),
        new Province("Quảng Ninh (Hạ Long)", 20.9599, 107.0425),
        new Province("Quảng Trị", 16.8163, 107.1003),
        new Province("Sóc Trăng", 9.6037, 105.9800),
        new Province("Sơn La", 21.3256, 103.9188),
        new Province("Tây Ninh", 11.3100, 106.0983),
        new Province("Thái Bình", 20.4463, 106.3366),
        new Province("Thái Nguyên", 21.5672, 105.8252),
        new Province("Thanh Hóa", 19.8067, 105.7852),
        new Province("Thừa Thiên Huế", 16.4637, 107.5909),
        new Province("Tiền Giang", 10.3600, 106.3600),
        new Province("Trà Vinh", 9.9347, 106.3453),
        new Province("Tuyên Quang", 21.8233, 105.2180),
        new Province("Vĩnh Long", 10.2537, 105.9722),
        new Province("Vĩnh Phúc", 21.3089, 105.6049),
        new Province("Yên Bái", 21.7168, 104.8986)
    };

    private VietnamProvinces() {
    }
}
