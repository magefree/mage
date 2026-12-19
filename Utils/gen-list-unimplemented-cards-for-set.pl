#!/usr/bin/perl -w

#author: North
use Text::Template;
use strict;
use Scalar::Util qw(looks_like_number);

my $dataFile = "mtg-cards-data.txt";
my $setsFile = "mtg-sets-data.txt";
my $templateFile = "templates/issue_tracker.tmpl";

my %sets;
my %knownSets;
my %setNamesByCode;
my %setCodesByName;

my @setCards;

open (DATA, $setsFile) || die "can't open $setsFile";
while(my $line = <DATA>) {
    chomp $line;
    my @data = split('\\|', $line);
    $knownSets{$data[0]} = $data[2];
    $setNamesByCode{uc($data[1])} = $data[0];
    $setCodesByName{$data[0]} = $data[1];
}
close(DATA);

my @basicLands = ("Plains", "Island", "Swamp", "Mountain", "Forest");

sub resolveSetName {
    my ($input) = @_;

    return $input if exists $setCodesByName{$input};

    my $setCode = uc($input);
    return $setNamesByCode{$setCode} if exists $setNamesByCode{$setCode};

    return undef;
}

# gets the set name
my $setInput = join(' ', @ARGV);
if(!$setInput) {
    print 'Enter a set name or code: ';
    $setInput = <STDIN>;
    chomp $setInput;
}

my $setName = resolveSetName($setInput);
while (!defined $setName)
{
    print ("Invalid set - '$setInput'\n");
    print ("  Possible sets you meant:\n");
    my $searchPrefix = $setInput;
    $searchPrefix =~ s/^(.).*/$1/;
    foreach my $name (sort keys (%knownSets))
    {
        my $code = $setCodesByName{$name};
        if ($name =~ m/^$searchPrefix/img || $code =~ m/^$searchPrefix/img)
        {
            print ("   '$name' ($code)\n");
        }
    }

    print 'Enter a set name or code: ';
    $setInput = <STDIN>;
    chomp $setInput;
    $setName = resolveSetName($setInput);
}

open (DATA, $dataFile) || die "can't open $dataFile";
while(my $line = <DATA>) {
    chomp $line;
    my @data = split('\\|', $line);
    if ($data[1] eq $setName) {
        push(@setCards, \@data);
    }
}
close(DATA);

open (DATA, $setsFile) || die "can't open $setsFile";
while(my $line = <DATA>) {
    chomp $line;
    my @data = split('\\|', $line);
    $sets{$data[0]}= $data[1];
}
close(DATA);

sub cardSort {
    if (!looks_like_number(@{$a}[2])) { return -1; }
    if (!looks_like_number(@{$b}[2])) { return 1; }
    if (@{$a}[2] < @{$b}[2]) { return -1; }
    elsif (@{$a}[2] == @{$b}[2]) { return 0;}
    elsif (@{$a}[2] > @{$b}[2]) { return 1; }
}

sub toCamelCase {
    my $string = $_[0];
    $string =~ s/\b([\w']+)\b/ucfirst($1)/ge;
    $string =~ s/[-,\s\'\.!@#*:\(\)\/\?"]//g;
    $string =~ s/\&/And/g;
    $string;
}

# Also index implemented card names directly from active SetCardInfo registrations
# (covers cards whose Java class name cannot be derived mechanically, e.g. "+2 Mace" -> Plus2Mace, "Override" -> OverrideCard)
my %implementedByName;
foreach my $setFile (glob("../Mage.Sets/src/mage/sets/*.java")) {
    open(my $sfh, '<', $setFile) || die "can't open $setFile";
    while (my $line = <$sfh>) {
        if ($line =~ /^\s*cards\.add\(new (?:ExpansionSet\.)?SetCardInfo\("((?:[^"\\]|\\.)+)"/) {
            my $name = $1;
            $name =~ s/\\"/"/g;
            $implementedByName{lc($name)} = 1;
        }
    }
    close($sfh);
}

# Check which cards are implemented
my %cardNames;
my %seenCards;  # Track which card names we've already processed
my @implementedCards;
my @unimplementedCards;
my $previousCollectorNumber = -1;
my %vars;

my $setAbbr = $sets{$setName};

foreach my $card (sort cardSort @setCards) {
    my $className = toCamelCase(@{$card}[0]);
    if ($className ~~ @basicLands) {
        next;
    }

    my $cardName = @{$card}[0];
    my $collectorNumber = @{$card}[2];

    # Skip if we've already processed this card name or is the back face of a card
    if (exists $seenCards{$cardName} or $previousCollectorNumber == $collectorNumber) {
        $seenCards{$cardName} = 1;
        next;
    }
    $seenCards{$cardName} = 1;
    $previousCollectorNumber = $collectorNumber;

    my $currentFileName = "../Mage.Sets/src/mage/cards/" . lc(substr($className, 0, 1)) . "/" . $className . ".java";
    my $cardNameForUrl = $cardName;
    $cardNameForUrl =~ s/ //g;
    $cardNameForUrl =~ s/[^a-zA-Z0-9]//g;
    my $cardEntry = "- [ ] In progress -- [$cardName](https://scryfall.com/search?q=!$cardNameForUrl%20e:$setAbbr)";

    if (-e $currentFileName || exists $implementedByName{lc($cardName)}) {
        # Card is implemented
        $cardNames{$cardName} = 0;
        my $implementedEntry = "- [x] [$cardName](https://scryfall.com/search?q=!$cardNameForUrl%20e:$setAbbr)";
        push(@implementedCards, $implementedEntry);
    } else {
        # Card is not implemented
        $cardNames{$cardName} = $collectorNumber;
        push(@unimplementedCards, $cardEntry);
    }
}

# Build the unimplemented URL for Scryfall
my $unimplementedUrl = "https://scryfall.com/search?q=s:$setAbbr%20%28";
my @unimplementedNumbers;
foreach my $cardName (sort keys %cardNames) {
    if ($cardNames{$cardName} != 0) {
        push(@unimplementedNumbers, "cn:$cardNames{$cardName}");
    }
}
# Scryfall's UI has a 1024 chracter limit for search queries, which realistically limits us to 100 card numbers for the search query
$unimplementedUrl .= join("%20or%20", @unimplementedNumbers[0 .. List::Util::min(99, $#unimplementedNumbers)] );
$unimplementedUrl .= "%29";

# Read template file
my $template = Text::Template->new(TYPE => 'FILE', SOURCE => $templateFile, DELIMITERS => [ '[=', '=]' ]);
$vars{'unimplementedCount'} = scalar(@unimplementedCards);
$vars{'implementedCount'} = scalar(@implementedCards);
$vars{'totalCount'} = scalar(@unimplementedCards) + scalar(@implementedCards);
$vars{'unimplemented'} = @unimplementedCards
    ? join("\n", sort @unimplementedCards)
    : "All cards currently implemented";
$vars{'implemented'} = join("\n", sort @implementedCards);
$vars{'setName'} = $setName;
$vars{'unimplementedUrl'} = $unimplementedUrl;
my $result = $template->fill_in(HASH => \%vars);
# Write the final issue tracker file
my $outputFile = "data/" . lc($sets{$setName}) . "_issue_tracker.txt";
open(OUTPUT, "> $outputFile") || die "can't open $outputFile for writing";
print OUTPUT $result;
close(OUTPUT);

print "Issue tracker generated: $outputFile\n";
print "Implemented cards: " . scalar(@implementedCards) . "\n";
print "Unimplemented cards: " . scalar(@unimplementedCards) . "\n";
