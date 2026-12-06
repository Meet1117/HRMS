package com.meetech.hrms.organization.entity;

/**
 * States and union territories of India (ISO 3166-2:IN codes). Stored by name; the branch's state
 * decides Professional Tax rules later (Phase 2).
 */
public enum IndianState {
    ANDAMAN_AND_NICOBAR_ISLANDS("AN", "Andaman and Nicobar Islands"),
    ANDHRA_PRADESH("AP", "Andhra Pradesh"),
    ARUNACHAL_PRADESH("AR", "Arunachal Pradesh"),
    ASSAM("AS", "Assam"),
    BIHAR("BR", "Bihar"),
    CHANDIGARH("CH", "Chandigarh"),
    CHHATTISGARH("CT", "Chhattisgarh"),
    DADRA_NAGAR_HAVELI_DAMAN_DIU("DH", "Dadra and Nagar Haveli and Daman and Diu"),
    DELHI("DL", "Delhi"),
    GOA("GA", "Goa"),
    GUJARAT("GJ", "Gujarat"),
    HARYANA("HR", "Haryana"),
    HIMACHAL_PRADESH("HP", "Himachal Pradesh"),
    JAMMU_AND_KASHMIR("JK", "Jammu and Kashmir"),
    JHARKHAND("JH", "Jharkhand"),
    KARNATAKA("KA", "Karnataka"),
    KERALA("KL", "Kerala"),
    LADAKH("LA", "Ladakh"),
    LAKSHADWEEP("LD", "Lakshadweep"),
    MADHYA_PRADESH("MP", "Madhya Pradesh"),
    MAHARASHTRA("MH", "Maharashtra"),
    MANIPUR("MN", "Manipur"),
    MEGHALAYA("ML", "Meghalaya"),
    MIZORAM("MZ", "Mizoram"),
    NAGALAND("NL", "Nagaland"),
    ODISHA("OR", "Odisha"),
    PUDUCHERRY("PY", "Puducherry"),
    PUNJAB("PB", "Punjab"),
    RAJASTHAN("RJ", "Rajasthan"),
    SIKKIM("SK", "Sikkim"),
    TAMIL_NADU("TN", "Tamil Nadu"),
    TELANGANA("TG", "Telangana"),
    TRIPURA("TR", "Tripura"),
    UTTAR_PRADESH("UP", "Uttar Pradesh"),
    UTTARAKHAND("UK", "Uttarakhand"),
    WEST_BENGAL("WB", "West Bengal");

    private final String isoCode;
    private final String label;

    IndianState(String isoCode, String label) {
        this.isoCode = isoCode;
        this.label = label;
    }

    public String isoCode() {
        return isoCode;
    }

    public String label() {
        return label;
    }
}
