package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

/** 2.22.0: the items of the large machines' controllers, blocks and hatches, with what they do. */
public class ItemBlockGrand extends ItemBlock {

    private static final String[] PART = { "The floor and walls of a large machine.", "Its brass frame: where things turn or stand.",
        "Its windows.", "Its shafts, drums and coils.", "Service position. Check the controller guide for allowed hatches.",
        "Lined coke oven masonry.", "Firebrick for a Bloomery.", "A kiln port. Any hatch may take its place." },
        HATCH = { "Only items go in through it.", "Only items come out of it.", "Only fluids go in through it.", "Only fluids come out of it.",
            "Only essentia and other magic go in through it.", "Takes EU; each lets its machine use 16 more amps.",
            "Gives a redstone signal while something stops its machine." };

    public ItemBlockGrand(Block b) {
        super(b);
        setHasSubtypes(true);
    }

    /** Null for a part or hatch. */
    public GrandKind kind(int damage) {
        if (!(field_150939_a instanceof BlockGrandMachine)) return null;
        int page = ((BlockGrandMachine) field_150939_a).page;
        GrandKind k = GrandKind.at(page, damage);
        return k == null ? GrandKind.at(page, 0) : k;
    }

    private int part(int damage) {
        return Math.min(((BlockGrandPart) field_150939_a).names().length - 1, damage & 7);
    }

    @Override
    public int getMetadata(int damage) {
        GrandKind k = kind(damage);
        return k != null ? k.ordinal() % GrandKind.PAGE : part(damage);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        GrandKind k = kind(s.getItemDamage());
        return "tile." + ValierTweaks.MODID + "." + (k != null ? k.id : ((BlockGrandPart) field_150939_a).names()[part(s.getItemDamage())]);
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString(), l = EnumChatFormatting.LIGHT_PURPLE.toString(), d = EnumChatFormatting.DARK_GRAY.toString();
        GrandKind k = kind(s.getItemDamage());
        if (k == null) {
            boolean hatch = ((BlockGrandPart) field_150939_a).hatches;
            tip.add(g + (hatch ? HATCH : PART)[part(s.getItemDamage())]);
            tip.add(d + (hatch ? "Optional: takes the place of a Service Casing." : "Hold G on a controller to see where it goes."));
            return;
        }
        tip.add(EnumChatFormatting.WHITE + k.tip());
        if (PowerRules.rotating(k)) {
            tip.add(g + k.tip());
            tip.add(l + "Put a turbine rotor in. Only the cable may stand before its front.");
            return;
        }
        if (k == GrandKind.LARGE_REACTOR) {
            tip.add(g + "Needs a UV core. Pipe in fuel and liquid air; coolant and an exciter give more.");
            tip.add(l + "Take the EU from the front (16 A, 64 A at x4) and the spent fuel out of any side.");
            return;
        }
        if (k == GrandKind.NAQUADAH_REFINERY) {
            tip.add(g + "Needs a UHV core, and 72 field restriction coils of one grade: 64 in slot 8, 8 in slot 9.");
            tip.add(l + "The ingredients go in the first seven slots. The coils stay.");
            return;
        }
        if (k == GrandKind.BIO_CHAMBER) {
            tip.add(g + "PCB front north? Place this controller eight blocks east. Match height and facing.");
            tip.add(l + "Use the PCB controller for all inputs, core, power and magic.");
            return;
        }
        if (k == GrandKind.WINDMILL) {
            tip.add(g + "Fit the real rotor block facing out, seven blocks above this controller.");
            tip.add(l + "Wind grinds one dry input. Magic speeds the mill. No voltage core.");
            return;
        }
        if (k == GrandKind.PRECISE) {
            tip.add(g + "Precision or ordinary assembly. IV core, four working amps maximum.");
            tip.add(l + "Fit 42 roof units, 21 floor casings and 42 EV+ glass by hand.");
            return;
        }
        if (k == GrandKind.PILE) {
            tip.add(g + "Sealed charcoal kiln. Load up to nine stacks of logs of any wood.");
            tip.add(l + "One brittle block per log. No core or fire. Magic speeds a paid job.");
            return;
        }
        if (k == GrandKind.TRANSFORM) {
            tip.add(g + "LuV molecular transformation. Four working amps, one lane.");
            tip.add(l + "Fit all six glass columns. The rear vent must stay open.");
            return;
        }
        if (k == GrandKind.FISHING) {
            tip.add(g + "LV or higher. Use 40 still water blocks. No rod or bait required.");
            tip.add(l + "Set circuit 14, 15 or 16. Keep space free for unstackable items.");
            return;
        }
        if (k == GrandKind.DIGESTER) {
            tip.add(g + "IV or higher. Check the Digester heat requirement in NEI.");
            tip.add(l + "Fit 16 matching heating coils on layer two. Leave the circuit unset.");
            return;
        }
        if (k == GrandKind.CHEMICAL) {
            tip.add(g + "Use the guide for all seven layers. Four working amps maximum.");
            tip.add(l + "Keep ingredients separate from the single catalyst in slot nine.");
            return;
        }
        if (k == GrandKind.BACKFILL) {
            tip.add(g + "Fills every hole below with concrete, from the bottom: 16 blocks each way at MV, 32 at HV, 64 at EV.");
            tip.add(l + "The circuit sets a smaller reach. Needs 144 mB of molten concrete a block.");
            return;
        }
        if (k == GrandKind.SOLAR_TOWER) {
            tip.add(g + "EV core or better. Sun and 36 to 340 Solar Tower Reflectors heat cold solar salt.");
            tip.add(l + "Keep a full ring under open sky. Feed magic for faster heating after warm-up.");
            return;
        }
        if (k == GrandKind.LAPOTRONIC) {
            tip.add(g + "EV to UV. One to five cell layers under a glass cap.");
            tip.add(l + "46 casings. 25 matching borosilicate glass plus 16 per layer.");
            tip.add(l + "9 matching cells per layer. Install energy and dynamo hatches at core tier.");
            tip.add(l + "Supply through the front. Supply drains excess after a downgrade. Discharge before breaking.");
            return;
        }
        if (k == GrandKind.ACTIVE_TRANSFORMER) {
            tip.add(g + "LuV to UV. One rear input and two outputs. Charge past half.");
            tip.add(l + "22 Power Casings, rear energy hatch, left dynamo and right dynamo.");
            tip.add(l + "Match cable ratings. Stack identical hatches to support paid current.");
            return;
        }
        if (k == GrandKind.MANUAL) {
            tip.add(g + "HV core minimum. Select Direct up or Direct down with the buffer empty.");
            tip.add(g + "One winding floor per tier. Feed the rear inlet and draw from the roof.");
            tip.add(l + "Magical charge buys extra amps. It never creates EU.");
            return;
        }
        if (k == GrandKind.THERMAL_WELL) {
            tip.add(g + "HV or higher. Put in a mining pipe for each block of its height. They stay.");
            tip.add(l + "Pipe in distilled water for superheated steam, or coolant for hot coolant.");
            return;
        }
        if (PowerRules.managed(k)) {
            if (PowerRules.source(k)) tip.add(g + "EU leaves the front. Other sides accept fuel or equipment.");
            else if (PowerRules.link(k)) tip.add(g + "Front out. Other sides in. A core sets the rated voltage.");
            tip.add(l + "2x / 3x / 4x on magical charge. Empty charge returns to 1x.");
            return;
        }
        tip.add(g + "Controller, " + k.shape.width() + " wide, " + k.shape.baseHeight() + " high, " + k.shape.min() + " deep.");
        if (k.shape.max() > k.shape.min()) tip.add(g + (k == GrandKind.BASIN ? "Rear banks" : "Crown trays")
            + " (0-2): each adds 25% of base capacity. Hold 1-3 projectors.");
        if (k == GrandKind.PCB || k == GrandKind.CIRCUIT_LINE) {
            tip.add(g + "Needs the 5x3 tray of parts inside, one layer above the controller.");
            tip.add(l + (k == GrandKind.PCB ? "Fine traces: twice the boards in four times the time." : "One imprint sets the line for good. Parts go in by NEI's order."));
            return;
        }
        if (k == GrandKind.RESEARCH || k == GrandKind.ASSEMBLY) {
            tip.add(g + (k == GrandKind.RESEARCH ? "Needs a UV core and your team's wireless computation." : "Needs an IV core and a written data stick, or your team's data bank."));
            tip.add(l + (k == GrandKind.RESEARCH ? "On magic each unit of computation counts 2, 3 or 4 times." : "Parts go in by slot, in NEI's order."));
            return;
        }
        if (k == GrandKind.COMPONENT || k == GrandKind.MOLECULAR) {
            tip.add(g + (k == GrandKind.COMPONENT ? "Needs 43 component assembly line casings and 30 UV glass inside." : "Needs an MV core and your own ME Interface beside the controller."));
            tip.add(l + (k == GrandKind.COMPONENT ? "Each casing tier above the recipe's halves the time." : "Crafts your network's crafting patterns, up to 64 at a time."));
            return;
        }
        if (k == GrandKind.SIPHON) {
            tip.add(g + "On a space station over a gas planet, EV core or better.");
            tip.add(l + "Mining pipes and depth 1 to 4 pick the gas, better coils save time.");
            return;
        }
        if (k == GrandKind.ELEVATOR) {
            tip.add(g + "IV core. Charges the modules of your own space elevator.");
            tip.add(l + "24 blocks from its controller, same height, face to face.");
            return;
        }
        if (k == GrandKind.FUSION) {
            tip.add(g + "LuV core or better, 1 to 16 energy hatches, matching coils.");
            tip.add(l + "Fills its EU store before the first ignition.");
            tip.add(l + "A Compact Fusion Computer in place one: 96 fusions at once or more.");
            return;
        }
        if (k == GrandKind.STAR_FORGE) {
            tip.add(g + "UMV core. Feeds your own Forge of the Gods its fuel.");
            tip.add(l + "9 blocks from its controller, same height, facing the same way.");
            return;
        }
        if (k == GrandKind.HARMONY) {
            tip.add(g + "UV core. Feeds your own Eye of Harmony hydrogen and helium.");
            tip.add(l + "7 blocks from its controller, same height, face to face.");
            return;
        }
        if (k == GrandKind.COOLING || k == GrandKind.EXTREME) {
            tip.add(g + k.tip());
            tip.add(l + "Fixed 5 x 7 x 5. It needs no EU: only its magic overclock costs charge.");
            return;
        }
        if (k == GrandKind.NUCLEAR_SALT) {
            tip.add(g + "IV core or better. Keep two air outlets above the roof open.");
            tip.add(l + "Fit 58 IV casings, 30 insulated, two matching IV+ energy hatches, two IV mufflers and maintenance.");
            tip.add(l + "Set the dial. Feed two fluids directly from the plant recipe.");
            return;
        }
        if (k == GrandKind.LFTR) {
            tip.add(g + "Core and four matched dynamos rated for the feed (EV, IV or LuV). Keep four roof vents open.");
            tip.add(g + "Reactor I 64 + 18, Reactor II 48, dynamos 4-7, four IV mufflers in 8 and maintenance in 9.");
            tip.add(g + "Warms up in 2,500 ticks. 32 A out of the front, up to 128 A on magic.");
            return;
        }
        if (k == GrandKind.SPARGE) {
            tip.add(g + "IV. 45 sparge tower exteriors in slot 1, maintenance hatch in slot 2.");
            tip.add(l + "Clear the central column. Feed gas and salt, drain all seven fluids.");
            return;
        }
        if (k == GrandKind.UNIVERSAL_ENGINE) {
            tip.add(g + "LuV+. Match the dynamo to the core. Leave the roof vent clear.");
            tip.add(l + "Barrels with 114 stable titanium casings and 72 PTFE frames.");
            tip.add(l + "39 inert, 20 intakes, 12 titanium pipe, 10 titanium firebox, then one dynamo.");
            tip.add(l + "Combustion promoter plus a GT diesel, gas or rocket fuel.");
            return;
        }
        if (k == GrandKind.ROCKETDYNE) {
            tip.add(g + "IV+. Match the dynamo to the core. Leave both sides and rear vent clear.");
            tip.add(l + "62 Turbodyne, 8 reinforced Inconel, 12 air intakes, 4 IV fluid inputs, a dynamo.");
            tip.add(l + "Use one GT rocket fuel and carbon dioxide. Allow time for ignition.");
            tip.add(l + "Liquid hydrogen improves rich feeds. Magic pays for the extra packets.");
            return;
        }
        if (k == GrandKind.MICROWAVE_GRINDER) {
            tip.add(g + "HV+. Keep 64 and 5 clean stainless casings in slots 8 and 9.");
            tip.add(l + "Slots 1 to 7 take mixed safe microwave loads. Clear the whole output first.");
            tip.add(l + "One prepaid pulse. Keep all 27 inner cells clear. No creature damage.");
            tip.add(l + "Optional owner Q-drop singles only. See the guide for security checks.");
            return;
        }
        if (k == GrandKind.ALGAE_POND) {
            tip.add(g + "MV+. Match the energy hatch and core. Glass must reach this tier.");
            tip.add(l + "5 to 9: 24 algae casings, 5 filters, 6 stainless frames, 64 glass, hatch.");
            tip.add(l + "Fill both open layers with 18 still water sources. Optional compost in 1 to 4.");
            return;
        }
        if (k == GrandKind.CULTURE_VAT) {
            tip.add(g + "HV+. Match the energy hatch and core. Check recipe glass and the retained focus.");
            tip.add(l + "5 to 9: focus, 43 clean stainless, 32 rated glass, output hatch, energy hatch.");
            tip.add(l + "Peak at half-full output. Optional radio hatch outside the rear wall, one up.");
            return;
        }
        if (k == GrandKind.DEEP_RIG) {
            tip.add(g + "UHV+. Loaded, authorized fluid field. One pulse per second.");
            tip.add(l + "1: 64 mining neutronium. 2: 20 tiered glass.");
            tip.add(l + "3: 12 advanced iridium. 4: 12 advanced computer.");
            tip.add(l + "5: 9 PBI pipes. Start at 1x1 with room for a full pulse.");
            return;
        }
        if (k == GrandKind.MASS_ARRAY) {
            tip.add(g + "IV+. Slots 7-9: 41 matter casings, 24 containment, 9 generation coils.");
            tip.add(l + "UU circuits 1-4. Amplifier 9/10 or 19/20. Recycle only plain items.");
            tip.add(l + "Two hollow floors and a clear vent above the centre.");
            return;
        }
        if (k == GrandKind.ZYNGEN) {
            tip.add(g + "EV+. 16 matching heating coils in slot 9.");
            tip.add(l + "Two isolated feeds. Tags go to 1-4. Load 5-8 by slot.");
            tip.add(l + "Keep the three-cell shaft and the roof vent clear.");
            return;
        }
        if (k == GrandKind.QUENCH) {
            tip.add(g + "EV+. 1 cobble, 2 stone, 3 redstone to obsidian. No liquid feed.");
            tip.add(l + "Slots 7 to 9: 54 thermal casings, 36 tungsten frames and 12 tiered glass.");
            tip.add(l + "Clear the roof vent. Check NEI for circuits 4 to 7.");
            return;
        }
        if (k == GrandKind.WAREHOUSE) {
            tip.add(g + "IV+. Match hatch to core. Slots 1-4 feed the map or a physical schematic.");
            tip.add(l + "5-9: 15 depot, 3 glass, 2 iron frames, 3 item pipe casings, energy hatch.");
            tip.add(l + "Keep the roof vent clear. Random unpacking requires empty output.");
            return;
        }
        if (k == GrandKind.VOID_MINER) {
            tip.add(g + "LuV core and energy. Stay in an allowed realm. 1-4 hold optional ore filters.");
            tip.add(l + "5-9: 15 mining, 42 frames, 6 bolted, 6 rebolted Osmiridium, LuV energy.");
            tip.add(l + "One or 16 draws. Gas raises yield at 1 mB per draw. Filters discard rolls.");
            return;
        }
        if (k == GrandKind.MEGA_CRACKER) {
            tip.add(g + "LuV+. 151 reinforced, 84 stainless, 162 matching glass.");
            tip.add(l + "Tray 2: 80 equal coils, 14 Naquadah sheets, 9 steel pipe casings.");
            tip.add(l + "For a higher core add three matched energy hatches on tray 2.");
            return;
        }
        if (k == GrandKind.PRISM) {
            tip.add(g + "UV+. Real Quantum Force Transformer recipes.");
            tip.add(l + "Tray 2 local barrels 236 pulse, 142 shield, 177 coils, 224 glass, 147 frames.");
            tip.add(l + "Slot 6 catalyst, 7 matching power hatch above UV. Plasma uses tanks 7 and 8.");
            return;
        }
        if (k == GrandKind.WYRM) {
            tip.add(g + "UV+. Native fusion crafting. Use real schematics.");
            tip.add(l + "Tray 2: 32 DEFC tier casings, 32 fusion casings, 8 fusion coil blocks.");
            tip.add(l + "Tier 4+ needs fusion II. Above UV add a matching energy hatch.");
            return;
        }
        if (k == GrandKind.VACUUM) {
            tip.add(g + "Vacuum or non-cell dehydrator. LuV or higher. 4 lanes.");
            tip.add(l + "Right tray 1-3: 10 Vacuum Casings, 24 matching coils, ordinary energy hatch matching the core.");
            tip.add(l + "Leave the top exhaust and centre air shaft clear. More heat can reduce cost.");
            return;
        }
        if (k == GrandKind.NANO_FORGE) {
            tip.add(g + "UEV+ pair of energy hatches. One job. Fit both sealed barrels on the right.");
            tip.add(l + "T1/2/3: 521/669/897 radiant casings, 170/170/254 stellar frames.");
            tip.add(l + "0/16/32 gearboxes then Carbon, Neutronium or Transcendent Metal nanite.");
            return;
        }
        if (k == GrandKind.MEGA_ALLOY) {
            tip.add(g + "UV+ pair of matching energy hatches. Up to 256 simultaneous melts.");
            tip.add(l + "Tray 2: barrel 218 blast casings, loose 56 containment coils, barrel 339 glass, barrel 360 coils.");
            tip.add(l + "Glass gates raw tier. Rows keep ingredient sets separate. Leave the top vent clear.");
            return;
        }
        if (k == GrandKind.PROCESSION) {
            tip.add(g + "LuV+ | 8 matching energy hatches left of a real written stick or wireless receiver.");
            tip.add(l + "Feed 16 ordered parts and up to 4 fluids. Keep the same grant through the last order.");
            tip.add(l + "One output stack per run. Overlapping stations draw power as they fill and drain.");
            return;
        }
        if (k == GrandKind.SOLAR_FACTORY) {
            tip.add(g + "HV+ matched hatches. Retain the three barrels and upgrade parts.");
            tip.add(l + "Tray 2: casing, frame, glass barrels. Precision stack, pipe stack, two energy hatches.");
            tip.add(l + "One wafer grade per bank. First five / last four, or pool all nine.");
            return;
        }
        if (k == GrandKind.QUANTUM) {
            tip.add(g + "ZPM+ | Computation for your team's wireless network, from the circuits of a computer rack.");
            tip.add(l + "No vents, no heat, nothing wears.");
            tip.add(l + "On magic 2, 3 or 4 times the computation for the same EU.");
            return;
        }
        if (k == GrandKind.DECAY) {
            tip.add(g + "EV+ | Neptunium, protactinium and radium dusts decay in loads of 576, in seconds.");
            tip.add(l + "512 EU a dust, and no store to fill first.");
            tip.add(l + "Radium leaves 25 mB of helium a dust, and up to 3 times that on magic.");
            return;
        }
        if (k == GrandKind.SMELTERY) {
            tip.add(g + "HV+ | Up to 576 items or buckets at once into all the essentia in them, mixed as they come.");
            tip.add(l + "240 essentia a second at HV, four times that with each better core, for 500 EU a point.");
            tip.add(l + "To essentia barrels by the Essentia to tag, or by tube from a hatch. No aura node, no flux.");
            return;
        }
        if (k == GrandKind.LEYHEART) {
            tip.add(g + "HV+ | Drinks essentia of any kind and makes EU of it.");
            tip.add(l + "Up to 16 A of its core's voltage, 64 A on magic. Tubes, or essentia barrels by the Magic tag.");
            tip.add(l + "Power leaves by the front, or with a LuV core goes to your wireless network.");
            return;
        }
        if (k == GrandKind.STARWELL) {
            tip.add(g + "HV+ | EU from starlight, and nothing else. It needs the open sky.");
            tip.add(l + "4 A of its core's voltage at night and in space, 2 A by day, half of that in rain. Four times as much on magic.");
            tip.add(l + "Power leaves by the front, or with a LuV core goes to your wireless network.");
            return;
        }
        if (k == GrandKind.MAELSTROM) {
            tip.add(g + "HV+ | Burns embers, aspect shards, wisp essence, blaze powder and every solid magic fuel of GregTech's.");
            tip.add(l + "Up to 16 A of its core's voltage, 64 A on magic. After five minutes of fire it gets twice as much of each.");
            tip.add(l + "Power leaves by the front, or with a LuV core goes to your wireless network.");
            return;
        }
        if (k == GrandKind.PILLAR) {
            tip.add(g + "UV+ | The Space Elevator for people, in 7 x 7 blocks. Step into the light and it carries you up to the map of worlds.");
            tip.add(l + "UV and UHV cores reach what the elevator's first motors do, UEV the farthest worlds.");
            tip.add(l + "It takes EU only for a trip. On magic it is faster and cheaper. Sneak in it to come down.");
            return;
        }
        if (k == GrandKind.EVERBLOOM) {
            tip.add(g + "MV+ | CropsNH's Industrial Farm with every unit, in one hall. Six beds.");
            tip.add(l + "A stack of 64 seeds of one strain fills all six beds. Up to six strains share them. The seeds are kept.");
            tip.add(l + "Every strain gets the climate it likes best. Water it, and give it any fertilizer for more.");
            return;
        }
        if (k == GrandKind.LIBRARIUM) {
            tip.add(g + "HV+ | All the pack's enchanting in one hall. A book it has read is known for good, and written on nine things at once.");
            tip.add(l + "Its ink is what you give it: mana from a pool beside it, life essence, essentia or liquid experience.");
            tip.add(l + "Exalt goes past the highest level: one more with an EV core, two with LuV, three with UV.");
            return;
        }
        if (k == GrandKind.OBSERVATORY) {
            tip.add(g + "HV+ | Keeps aura nodes as stars: 4 with an HV core, up to 12. Put them in jarred.");
            tip.add(l + "Their vis fills wands, feeds vis relays within 8 blocks, and runs any machine that names its tag under Magic from.");
            tip.add(l + "It grows them on shards and primal essentia, and joins two into one by fixed rules. Nothing is left to luck. A star is never lost.");
            return;
        }
        if (k == GrandKind.GROVE) {
            tip.add(g + "MV+ | Botania's pool, altar, petals, Pure Daisy and elven trades in one hall. It makes its own mana.");
            tip.add(l + "It eats food, fuel from coal up, leaves and flowers. Eight kinds in turn bring it into full bloom, and bloom makes more mana.");
            tip.add(l + "The same food again and again counts for less. Runes are lent, not used up. Fill pools gives its mana to pools that touch the controller.");
            return;
        }
        if (k == GrandKind.CHALICE) {
            tip.add(g + "MV+ | Blood Magic's altar at every tier and the Ritual of Binding, up to 64 at once.");
            tip.add(l + "Life essence from its tank, then from your own network. Fill network pours the tank into it, no orb needed.");
            tip.add(l + "A Duskbell Arena on Altar within 8 blocks fills it with life essence.");
            return;
        }
        if (k == GrandKind.MOONSHADE) {
            tip.add(g + "MV+ | All the alchemy in one: crucible, Witchery's brews, Blood Magic's chemistry set, Botania's brewery and petals, potions.");
            tip.add(l + "Three quarters of the essentia, life essence and mana. No altar, no hat, no waiting. Mana comes from a pool beside it.");
            tip.add(l + "It warms while it keeps making the same thing: up to 15% more, and 30% under a full moon.");
            return;
        }
        if (k == GrandKind.STARFALL) {
            tip.add(g + "IV+ | Calls Blood Magic's meteors by the same focus. Nothing lands in the world.");
            tip.add(l + "All ore and no stone. Each core above IV doubles how many fall at once.");
            tip.add(l + "Life essence from its tank, then from your own network. It needs the open sky.");
            return;
        }
        if (k == GrandKind.CROWN) {
            tip.add(g + "UMV+ | The Forge of the Gods and its four modules in one: smelts, melts, makes plasma, quark gluon plasma and magmatter.");
            tip.add(l + "It ascends seven times by what the forge's upgrades ask for. The offerings stay in it and come back when it is broken.");
            tip.add(l + "No fuel, no shards, no milestones. Overclocks cost no more EU.");
            return;
        }
        if (k == GrandKind.ECLIPSE) {
            tip.add(g + "UIV+ | Both antimatter machines in one, and a reserve that never shrinks.");
            tip.add(l + "Grow makes antimatter from protomatter. Power turns the growth into EU as it comes and keeps the reserve.");
            tip.add(l + "It pays from and to your team's wireless EU network.");
            return;
        }
        if (k == GrandKind.DAYSTAR) {
            tip.add(g + "UEV+ | The Dyson Swarm Ground Unit in 9 x 9 blocks.");
            tip.add(l + "No computer, few modules lost, and full sun in any dimension.");
            tip.add(l + "Power leaves by the front or goes to your wireless network. Recall gives the modules back.");
            return;
        }
        if (k == GrandKind.STARDOCK) {
            tip.add(g + "UV+ | The Space Elevator's Assembler, Mining and Pumping modules in one, and no elevator.");
            tip.add(l + "A better core flies more at once.");
            tip.add(l + "What lies under Make decides: a space part, a cell of a fluid, or an ore.");
            return;
        }
        if (k == GrandKind.STILLPOINT) {
            tip.add(g + "UMV+ | Every recipe of the five Bose-Einstein machines, straight from molten fluids and parts.");
            tip.add(l + "Nanites set its pace.");
            tip.add(l + "Nanites stay in it. More of them make it faster, up to 30,720. Better ones do every step.");
            return;
        }
        if (k == GrandKind.CHIPWORKS) {
            tip.add(g + "UHV+ | Every circuit of the Nanochip Assembly Complex, straight from its real parts.");
            tip.add(l + "No modules, conveyors or colours.");
            tip.add(l + "Put the circuit under Make. Its parts go to drawers inside, up to 21 kinds.");
            return;
        }
        if (k == GrandKind.COLLIDER) {
            tip.add(g + "UV+ | The recipes of the Beam Crafter, with the particles of the Large Hadron Collider made on the spot.");
            tip.add(l + "No beam to aim.");
            tip.add(l + "64 CMS, ATLAS, ALICE and LHCb casings in the middle tray open the kinds of their detectors. They stay.");
            return;
        }
        if (k == GrandKind.PLASMA) {
            tip.add(g + "UIV+ | The recipes of the Transcendent Plasma Mixer and the Plasma Forge.");
            tip.add(l + "16 heating coils go in the middle tray to forge.");
            tip.add(l + "Pays from your team's wireless EU network if that holds enough, and from cables if not.");
            return;
        }
        if (k == GrandKind.ARENA) {
            tip.add(g + "EV+ | The drops and experience of the mobs in up to 8 Powered Spawners, and no mob in the world.");
            tip.add(l + "21 kills at once on an EV core, 4 times more with each core. A weapon adds damage and Looting, and doesn't wear.");
            tip.add(l + "Rare drops come up to 3 times as often on magic. An altar within 8 blocks can have the blood.");
            return;
        }
        if (k == GrandKind.SCRIPTORIUM) {
            tip.add(g + "MV+ | Finishes research notes with the vis of nodes in jars.");
            tip.add(l + "Takes a tenth less vis than a Research Completer. Magic saves up to two thirds more.");
            tip.add(l + "The nodes are used up: put in spare ones. Read the finished note yourself.");
            return;
        }
        if (k == GrandKind.XL_PLASMA) {
            tip.add(g + "ZPM+. Fit twelve matched GT rotors. Leave room for cooled fluid.");
            tip.add(l + "Three barrels. 352 reinforced plasma turbine casings, 72 tungstensteel pipe casings and 100 Naquadah coils.");
            tip.add(l + "36 tiered glass, 32 tungstensteel frames and 16 turbine shafts. Accepts registered plasma with a cooled return.");
            return;
        }
        if (k == GrandKind.XL_GAS) {
            tip.add(g + "LuV+. Fit twelve matched GT rotors. Keep four vents clear.");
            tip.add(l + "Four barrels. 346 reinforced gas turbine casings, 76 steel pipe casings, 104 tiered glass, 80 stainless frames.");
            tip.add(l + "20 MV solenoids and 16 turbine shafts. GT turbine gases except benzene.");
            return;
        }
        if (k == GrandKind.XL_SC) {
            tip.add(g + "ZPM+. Fit 12 matched GT rotors across both trays.");
            tip.add(l + "Two barrels. 440 reinforced SC turbine casings, 100 black plutonium item pipe casings.");
            tip.add(l + "36 tiered glass, 34 naquadah frames, 20 MV solenoids, 16 turbine shafts.");
            tip.add(l + "Supercritical to superheated. Dense stays dense. Send returns to a Gale Choir.");
            return;
        }
        if (k == GrandKind.XL_HP) {
            tip.add(g + "IV+. Fit 12 turbine rotors of one size and material, across both trays.");
            tip.add(l + "Two barrels. 440 reinforced HP steam turbine casings and 100 titanium pipe casings.");
            tip.add(l + "36 tiered glass, 34 titanium frames, 20 MV solenoids, 16 turbine shafts.");
            tip.add(l + "Superheated to steam. Dense stays dense. Send the return to a Tempest Choir.");
            return;
        }
        if (k == GrandKind.XL_STEAM) {
            tip.add(g + "EV+. Fit 12 turbine rotors of the same size and material in order across both trays.");
            tip.add(l + "Two barrels first. 440 reinforced steam turbine casings, then 100 steel pipe casings.");
            tip.add(l + "36 tiered glass, 34 steel frames, 20 MV solenoids, 16 turbine shafts.");
            tip.add(l + "Ordinary or dense steam, distilled water out. Front EU output. Loose trades efficiency for speed.");
            return;
        }
        if (k == GrandKind.HTGR) {
            tip.add(g + "IV pump. Two trays for parts. Use slot 18 for a packed LV+ barrel of 100 to 10,000 finished TRISO fuel.");
            tip.add(l + "Fill 512,000 mB helium. Separate IC2 coolant and distilled water lines speed the cycle.");
            tip.add(l + "Reserve hot coolant, steam and a burned fuel output. Drain before moving.");
            return;
        }
        if (k == GrandKind.THORIUM) {
            tip.add(g + "IV. 500 radiation-proof casings, packed MV+ pellet barrel in slot 9.");
            tip.add(l + "Keep 730,000 mB helium. Pump IC2 coolant and drain hot coolant.");
            tip.add(l + "Use Drain before moving. Low stock needs extra IV energy hatches.");
            return;
        }
        if (k == GrandKind.FUEL_PROCESSING) {
            tip.add(g + "EV+ core and hatch. Fluid-only recipes. Clear the level 2 rear vent.");
            tip.add(l + "Slots 1-4 need 17 seals, 7 structural, 5 containment and 4 shields.");
            tip.add(l + "5-7 maintenance, LuV muffler, power. 8-9 extra EV fluid inputs.");
            return;
        }
        if (k == GrandKind.OXIDE) {
            tip.add(g + "EV. Maintenance hatch, then 3 YSZ units. Gas fuel and oxygen in, front EU and steam out.");
            tip.add(l + "IV upgrade: replace all 3 with GDC, put a Mk II cell in slot 5. Drain superheated steam.");
            return;
        }
        if (PowerRules.engine(k)) {
            tip.add(g + k.tip());
            tip.add(l + "Up to three more of its GregTech controller in its slots, each as good as another engine.");
            return;
        }
        if (k == GrandKind.AIR_FILTER) {
            tip.add(g + k.tip());
            tip.add(l + "Cleans the 9 loaded chunks around it; 25 or 49 with a better air filter controller inside.");
            return;
        }
        if (k == GrandKind.THERMAL_BOILER) {
            tip.add(g + k.tip());
            tip.add(l + "Four loads a second with an EV core, four more with each better one. It needs no EU.");
            return;
        }
        if (k == GrandKind.COPIER) {
            tip.add(g + "Needs an EV core. Copies the element on a data orb, or carves blocks.");
            tip.add(l + "The orb stays. To carve, set a target in the filter or a circuit number.");
            return;
        }
        if (k == GrandKind.FARM || k == GrandKind.GREENHOUSE || k == GrandKind.ARBOR) {
            if (k == GrandKind.GREENHOUSE) {
                tip.add(g + "EV+. Sticks, Seed bed or Garden for plain crops.");
                tip.add(l + "Garden keeps one seed type. Supply 1 bucket per plant.");
            } else tip.add(g + (k == GrandKind.ARBOR ? "The sapling stays. It wears out no tools." : "Tends CropsNH sticks inside, or grows in a seed bed."));
            tip.add(l + "Magic makes it 2x, 3x or 4x as fast for no more EU.");
            return;
        }
        if (OreKinds.contains(k)) {
            tip.add(g + "Needs an EV core or better, and room for every product.");
            tip.add(g + (k == GrandKind.LAPIDARY ? "A whole ore line in one: 320 ores at once at EV." : k == GrandKind.MILL ? "One ball lasts longer: a whole batch costs one use." : "Keeps to the first milled ore it is given."));
        }
        if (k == GrandKind.RAIN) {
            tip.add(g + "Needs an HV core or higher, and no EU. Up to 8 buckets of steam a tick for each tier.");
            tip.add(l + "Magic makes that x2, x3 or x4.");
            return;
        }
        if (k.kiln()) {
            tip.add(g + "No EU. " + 2 * k.each + " batches at once at LV, " + k.each + " more each tier.");
            tip.add(l + "Magic boosts speed to x2, x3 or x4. Keep the centre clear.");
            return;
        }
        if (k.thermal()) {
            int t = k == GrandKind.INFERNAL || k == GrandKind.PYRO ? 2 : k == GrandKind.ALLOY_CRUCIBLE ? 4 : 3;
            tip.add(g + "Requires " + ItemVoltageCore.NAME[t] + " core or higher.");
            tip.add(l + "Up to " + ((t + 1) * k.each) + " at that tier, " + k.each + " more per tier.");
        } else if (k.batches()) tip.add(g + String.valueOf(2 * k.each) + " recipes at once at LV, " + k.each + " more each tier.");
        tip.add(g + "Compatible Voltage Cores reach UXV.");
        tip.add(g + "Takes EU, items and fluids through any block, or by tag.");
        tip.add(l + "Runs on magic alone too, and overclocks on it, up to x4.");
        tip.add(d + "Hold G for how to build it.");
    }
}
