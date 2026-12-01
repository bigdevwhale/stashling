"""The Stashlings: who they are and what they look like (for tools/gen_art.py). Ids match domain/Species.kt."""

FOUR = "exactly four legs, two eyes, one tail."
BIRD = "exactly two legs and two wings, two eyes, one beak, no arms."

SPECIES = {
    # the ten keepers of the kinds of finds, and the dragon of treasures
    "worm": dict(desc="a plump little bookworm: a soft cream-and-ochre segmented caterpillar with small round wire reading spectacles and a tiny knitted scarf",
                 anatomy="a caterpillar body with six tiny stubby legs at the front and a few soft prolegs, two eyes, no arms, no wings.",
                 heap="rolled parchment scrolls", elder=", with a longer white scarf"),
    "owl": dict(desc="a small round tawny owl with soft brown-and-cream speckled feathers and big amber eyes",
                anatomy=BIRD, heap="small clear glass crystals"),
    "hedgehog": dict(desc="a hedgehog with soft brown spines and a small linen apron",
                     anatomy="exactly four short legs, two eyes, a pointed nose.", heap="little jam jars"),
    "fox": dict(desc="a red fox wanderer with a small leather satchel across its body",
                anatomy=FOUR, heap="folded old maps"),
    "magpie": dict(desc="a magpie, black and white with a soft blue-green sheen on its wings and long tail",
                   anatomy=BIRD, heap="shiny rings, buttons and jewels"),
    "cricket": dict(desc="a small green cricket musician with long antennae and a tiny wooden fiddle",
                    anatomy="an insect with exactly six thin legs, two antennae, two eyes.", heap="little brass bells"),
    "mouse": dict(desc="a grey field mouse librarian with round ears and a tiny red waistcoat",
                  anatomy=FOUR, heap="tiny leather-bound books"),
    "mole": dict(desc="a velvety dark-grey mole with pink paws and a little leather tool apron",
                 anatomy="exactly four legs with broad digging front paws, small eyes.", heap="small keys and brass tools"),
    "moth": dict(desc="a soft fluffy moth with wide pale peach-and-cream wings with faint patterns and feathery antennae",
                 anatomy="an insect with exactly six thin legs, four wings, two feathery antennae.", heap="shards of stained glass"),
    "spider": dict(desc="a small round fuzzy spider, soft lilac-grey, with a kind face, a weaver with a little spool of silver thread",
                   anatomy="exactly eight thin legs, a round body, kind eyes.", heap="flat stones carved with runes"),
    "dragon": dict(desc="a small dragon, soft moss-green scales with a pale gold belly, small leathery wings and little horns",
                   anatomy="exactly four legs, two wings, one tail, two eyes.", heap="old gold coins"),
    # rare guests that come for milestones and keep the owner's own collections
    "squirrel": dict(desc="a red squirrel with a big fluffy tail and tufted ears", anatomy=FOUR, heap="hazelnuts and acorns"),
    "raven": dict(desc="a glossy black raven with a thoughtful look", anatomy=BIRD, heap="old silver spoons and keys"),
    "frog": dict(desc="a small green frog with golden eyes and a tiny straw hat", anatomy="exactly four legs, two eyes, no tail.", heap="smooth river pebbles"),
    "badger": dict(desc="a stout badger with a black-and-white striped face", anatomy=FOUR, heap="small wooden boxes"),
    "otter": dict(desc="a sleek brown otter", anatomy=FOUR, heap="sea shells"),
    "snail": dict(desc="a snail with a spiral cream-and-rust shell and gentle eye stalks",
                  anatomy="a snail body with exactly ONE shell in every cell (never two shells), two eye stalks, no legs, no arms; when it carries the bundle, the bundle is tied on top of its one shell.", heap="tiny clay pots"),
    "bat": dict(desc="a small brown fruit bat with soft fur and big ears", anatomy="two wings with small claws, two legs, two eyes.", heap="little lanterns"),
    "hare": dict(desc="a brown hare with long ears and long legs", anatomy=FOUR, heap="carrots and clover"),
    "raccoon": dict(desc="a raccoon with a dark mask and a ringed tail", anatomy=FOUR, heap="buttons and bottle caps"),
    "beaver": dict(desc="a beaver with a flat tail and a pencil behind its ear", anatomy=FOUR, heap="neat wood chips and sticks"),
    "salamander": dict(desc="a small fire salamander, black with soft yellow spots", anatomy=FOUR, heap="warm glowing embers in a little pile"),
    "turtle": dict(desc="an old tortoise with a domed patterned shell", anatomy="exactly four legs, one shell, two eyes.", heap="old pocket watches"),
}
