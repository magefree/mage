import json
import os
import re
import sys
import time
import unicodedata
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

# Function to fetch data from a given URL
def fetch_data(url):
    all_data = []
    while url:
        req = Request(
            url,
            headers={
                'User-Agent': 'mage-scryfall-sync/1.0',
                'Accept': 'application/json'
            }
        )
        try:
            with urlopen(req) as response:
                payload = json.loads(response.read().decode('utf-8'))
        except HTTPError as e:
            raise RuntimeError(f"HTTP error {e.code} for {url}") from e
        except URLError as e:
            raise RuntimeError(f"Network error for {url}: {e.reason}") from e

        all_data.extend(payload['data'])
        url = payload.get('next_page')
    return {'data': all_data}

# Function to check if file is stale (older than 12 hours)
def is_file_stale(file_path, hours=12):
    if not os.path.exists(file_path):
        return True  # File doesn't exist, so it's "stale"

    file_mod_time = os.path.getmtime(file_path)
    file_age = time.time() - file_mod_time
    return file_age > (hours * 3600)  # Convert hours to seconds

# Convert collector number to int
def extract_collector_number(card_json):
    try:
        string = re.sub(r'\D', '', card_json['collector_number'])
        if not string:
            return 0
        return int(string)
    except KeyError:
        return 0

def is_basic_land(card):
    if card.get('type_line', '').startswith('Basic Land'):
        return True
    return any(face.get('type_line', '').startswith('Basic Land') for face in card.get('card_faces', []))

# Function to replace accented characters with ASCII equivalents
def replace_accented_chars(text):
    """
    Replace accented characters with their ASCII equivalents
    e.g., ā -> a, é -> e, ñ -> n, etc.
    """
    # Normalize to NFD (decomposed form) and remove combining characters
    normalized = unicodedata.normalize('NFD', text)
    ascii_text = ''.join(char for char in normalized if unicodedata.category(char) != 'Mn')
    return ascii_text

# Function to create a card output line
def create_face_line(set_name, collector_number, rarity, card, power, toughness):
    name = replace_accented_chars(card.get('name', '').replace('"', ''))
    mana_cost = card.get('mana_cost', '')
    type_line = card.get('type_line', '').replace('—', '-')
    if not power:
        power = card.get('power', '')
    if not toughness:
        toughness = card.get('toughness', '')
    oracle_text = (
        card.get('oracle_text', '')
        .replace('\n', '$')
        .replace('—', '--')
        .replace('•', '*')
        .replace(' | ', '$')
        .strip()
    )
    oracle_text = re.sub(r" \([^\)]*\)", "", oracle_text)
    # Replace accented characters in oracle text
    oracle_text = replace_accented_chars(oracle_text)

    if card.get('loyalty'):
        toughness = card.get('loyalty', '')
        return f"{name}|{set_name}|{collector_number}|{rarity}|{mana_cost}|{type_line}|{toughness}|{oracle_text}|\n"
    if 'Spacecraft' in card.get('type_line', ''):
        station_pattern = r"(\d+\+)"
        oracle_text = re.sub(station_pattern, r"STATION \1", oracle_text)
        return f"{name}|{set_name}|{collector_number}|{rarity}|{mana_cost}|{type_line}|||{oracle_text}${power}/{toughness}|\n"
    else:
        return f"{name}|{set_name}|{collector_number}|{rarity}|{mana_cost}|{type_line}|{power}|{toughness}|{oracle_text}|\n"

def create_card_line(set_name, collector_number, rarity, card):
    return create_face_line(set_name, collector_number, rarity, card, card.get('power', ''), card.get('toughness', ''))

rarity_map = {
    'common': 'C',
    'uncommon': 'U',
    'rare': 'R',
    'mythic': 'M'
}

def parse_set_codes(argv):
    if len(argv) > 1:
        candidates = argv[1:]
    else:
        user_input = input("Enter space-separated set codes: ").strip()
        if not user_input:
            raise SystemExit("No set codes provided.")
        candidates = user_input.split()

    set_codes = []
    for code in candidates:
        normalized = code.strip().lower()
        if not re.fullmatch(r'[a-z0-9]+', normalized):
            raise SystemExit(f"Invalid set code: {code}")
        set_codes.append(normalized)

    return set_codes

# Loop through each set
utils_dir = os.path.dirname(os.path.abspath(__file__))
data_dir = os.path.join(utils_dir, "data")
os.makedirs(data_dir, exist_ok=True)
sets_data = parse_set_codes(sys.argv)
for set_code in sets_data:
    file_path = os.path.join(data_dir, set_code.upper() + "-scryfall.json")

    # Check if file doesn't exist or is stale (older than 24 hours)
    if is_file_stale(file_path, 24):
        print(f"Fetching fresh data for {set_code} (file is stale or doesn't exist)...")
        query = urlencode({'q': f's:{set_code}', 'order': 'set', 'unique': 'prints', 'include_extras': 'true'})
        jsn = fetch_data(f"https://api.scryfall.com/cards/search?{query}")
        print(f"https://api.scryfall.com/cards/search?{query}")
        with open(file_path, 'w') as file:
            json.dump(jsn, file)
        print(f"Saved fresh data to {file_path}")
    else:
        print(f"Using existing data for {set_code} (file is fresh)")

    output = ""
    with open(file_path, 'r', encoding='utf-8') as file:
        cards_data = json.load(file)['data']

    # Loop through each set, handling pagination
    # cards_data.sort(key=extract_collector_number)
    # cards_data_sorted = sorted(cards_data['data'], key=lambda x: int(x['collector_number']))
    for card in cards_data:
        if is_basic_land(card):
            continue
        rarity = rarity_map.get(card['rarity'].lower(), 'C')
        p = card.get('power', '')
        t = card.get('toughness', '')
        if 'card_faces' in card:
            if card['layout'] == 'prepare':
                output += create_face_line(card['set_name'], card['collector_number'], rarity, card['card_faces'][0], p, t)
            else:
                for face in card['card_faces']:
                    output += create_face_line(card['set_name'], card['collector_number'], rarity, face, p, t)
        else:
            output += create_card_line(card['set_name'], card['collector_number'], rarity, card)

    # Replace in place: remove existing lines for this set, then append new ones
    data_file_path = os.path.join(utils_dir, 'mtg-cards-data.txt')
    set_name = cards_data[0]['set_name'] if cards_data else None

    if set_name:
        if os.path.exists(data_file_path):
            with open(data_file_path, 'r', encoding='utf-8') as f:
                existing_lines = f.readlines()
            insert_pos = None
            kept_lines = []
            for line in existing_lines:
                parts = line.split('|')
                if len(parts) >= 2 and parts[1] == set_name:
                    if insert_pos is None:
                        insert_pos = len(kept_lines)
                    # drop the old line; new lines will be inserted at insert_pos
                else:
                    kept_lines.append(line)
            if insert_pos is None:
                insert_pos = len(kept_lines)  # new set — append to end
        else:
            kept_lines = []
            insert_pos = 0

        new_lines = output.splitlines(keepends=True)
        kept_lines[insert_pos:insert_pos] = new_lines

        with open(data_file_path, 'w', encoding='utf-8') as f:
            f.writelines(kept_lines)
        print(f"Updated {data_file_path} with {len(output.splitlines())} lines for '{set_name}'")
