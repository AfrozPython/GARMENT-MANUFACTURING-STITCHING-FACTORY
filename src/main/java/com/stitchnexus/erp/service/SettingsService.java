package com.stitchnexus.erp.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SettingsService {

    public record StitchingOpSpec(
            String productType, String operationName, int standardStitchCount,
            int minPermittedStitch, int maxPermittedStitch, String stitchType,
            String stitchDensitySpi, double standardMinutes, String seamSpec, String acceptanceCriteria) {}

    private final Map<String, Object> factoryConfig = new ConcurrentHashMap<>();
    private final List<StitchingOpSpec> operationSpecs = Collections.synchronizedList(new ArrayList<>());

    public SettingsService() {
        // Configurable factory & payroll policy defaults (never hardcoded unverified legal rates)
        factoryConfig.put("companyName", "STITCH NEXUS APPAREL & TEXTILE PVT. LTD.");
        factoryConfig.put("dailyProductionTarget", 2500);
        factoryConfig.put("targetEfficiencyPct", 85.0);
        factoryConfig.put("targetFpyPct", 95.0);
        factoryConfig.put("maxFabricWastagePct", 5.0);
        factoryConfig.put("excessStitchThresholdPct", 10.0);
        factoryConfig.put("standardShiftHours", 8.0);
        factoryConfig.put("standardBreakMinutes", 45);
        factoryConfig.put("overtimeMultiplier", 2.0);
        factoryConfig.put("qualityIncentiveMinFpyPct", 94.0);
        factoryConfig.put("qualityIncentiveBonusPct", 12.0);
        factoryConfig.put("attendanceIncentiveMinDays", 25);
        factoryConfig.put("attendanceIncentiveAmountInr", 1500.0);
        factoryConfig.put("statutoryPfRatePct", 12.0);
        factoryConfig.put("statutoryEsiRatePct", 0.75);
        factoryConfig.put("payrollPolicyNote", "Configurable per Indian labour & wage policy; review statutory rates with HR/Compliance.");

        // Default stitching operation specifications
        addSpec("Formal Shirt", "Collar Attachment", 180, 170, 195, "Lockstitch 301", "12 SPI", 2.8, "6mm seam allowance, balanced tension", "Zero puckering, symmetric collar tips");
        addSpec("Formal Shirt", "Shoulder Stitching", 120, 112, 130, "Lockstitch 301", "12 SPI", 1.5, "Double topstitch 5mm", "Even stitch line, no skipped stitches");
        addSpec("Formal Shirt", "Side Seam Stitching", 240, 225, 258, "5-Thread Overlock", "10 SPI", 2.2, "10mm overlock + safety stitch", "Flat seam, zero loose thread");
        addSpec("Formal Shirt", "Sleeve Attachment", 210, 198, 225, "Lockstitch 301", "11 SPI", 2.4, "Armhole eased evenly", "No pleats or gathers");
        addSpec("Formal Shirt", "Button Placket Stitching", 160, 150, 172, "Lockstitch 301", "12 SPI", 1.9, "25mm folded placket", "Straight edge, aligned buttonholes");
        addSpec("Trousers & Jeans", "Waistband Stitching", 260, 245, 280, "Chainstitch 401", "9 SPI", 3.5, "Twin-needle waistband", "Consistent width, no roping");
        addSpec("Trousers & Jeans", "Zip Installation", 145, 135, 158, "Lockstitch 301", "10 SPI", 2.6, "J-stitch fly front", "Smooth zip glide, clean bartack");
        addSpec("Trousers & Jeans", "Inseam", 290, 275, 310, "Feed-off-the-arm", "9 SPI", 2.8, "Double felled seam", "Zero open seam");
        addSpec("T-Shirt", "Neck Rib Attachment", 130, 122, 142, "4-Thread Overlock", "12 SPI", 1.4, "Even rib stretch", "No waviness around neckline");
        addSpec("T-Shirt", "Bottom Hemming", 175, 165, 190, "Flatlock 602", "11 SPI", 1.3, "20mm coverstitch hem", "No skipped stitches on overlap");
        addSpec("Children's Play Tent", "Panel Stitching", 320, 300, 345, "Heavy Lockstitch", "8 SPI", 4.2, "Reinforced 12mm double seam", "High tensile pull resistance");
        addSpec("Children's Play Tent", "Seam Sealing", 280, 265, 300, "Taped Seam", "8 SPI", 3.8, "Waterproof seam tape bonded", "Zero pinholes or tape lift");
        addSpec("Children's Play Tent", "Zipper Attachment", 200, 188, 215, "Heavy Lockstitch", "9 SPI", 3.0, "Child-safe enclosed puller", "Smooth operation, EN-71 pull test");
    }

    private void addSpec(String p, String op, int std, int min, int max, String type, String spi, double smv, String seam, String acc) {
        operationSpecs.add(new StitchingOpSpec(p, op, std, min, max, type, spi, smv, seam, acc));
    }

    public Map<String, Object> getConfig() {
        return new LinkedHashMap<>(factoryConfig);
    }

    public Map<String, Object> updateConfig(Map<String, Object> updates) {
        updates.forEach((k, v) -> {
            if (v != null) factoryConfig.put(k, v);
        });
        return getConfig();
    }

    public List<StitchingOpSpec> getOperationSpecs() {
        return new ArrayList<>(operationSpecs);
    }

    public StitchingOpSpec addOperationSpec(StitchingOpSpec spec) {
        operationSpecs.removeIf(s -> s.productType().equalsIgnoreCase(spec.productType())
                && s.operationName().equalsIgnoreCase(spec.operationName()));
        operationSpecs.add(spec);
        return spec;
    }

    public Optional<StitchingOpSpec> findOpSpec(String productType, String operationName) {
        return operationSpecs.stream()
                .filter(s -> s.productType().equalsIgnoreCase(productType) && s.operationName().equalsIgnoreCase(operationName))
                .findFirst()
                .or(() -> operationSpecs.stream()
                        .filter(s -> s.operationName().equalsIgnoreCase(operationName))
                        .findFirst());
    }
}
