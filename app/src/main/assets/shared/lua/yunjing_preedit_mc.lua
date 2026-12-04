local m1 = {
  ["0"] = "p",
  ["1"] = "pʰ",
  ["2"] = "bʱ",
  ["3"] = "m",
  ["5"] = "t",
  ["6"] = "tʰ",
  ["7"] = "dʱ",
  ["8"] = "n",
  ["A"] = "ȶ",
  ["B"] = "ȶʰ",
  ["C"] = "ȡʱ",
  ["D"] = "ȵ",
  ["F"] = "ts",
  ["G"] = "tsʰ",
  ["H"] = "dzʱ",
  ["I"] = "s",
  ["J"] = "z",
  ["K"] = "tʃ",
  ["L"] = "tʃʰ",
  ["M"] = "dʒʱ",
  ["N"] = "ʃ",
  ["O"] = "ʐ",
  ["P"] = "tɕ",
  ["Q"] = "tɕʰ",
  ["R"] = "dʑʱ",
  ["S"] = "ɕ",
  ["T"] = "ʑ",
  ["U"] = "k",
  ["V"] = "kʰ",
  ["W"] = "ɡʱ",
  ["X"] = "ŋ",
  ["Z"] = "",
  ["a"] = "x",
  ["b"] = "ɣ",
  ["c"] = "ɣ",
  ["d"] = "j",
  ["e"] = "l",
  ["f"] = "nʑ",
}

local m2 = {
  ["0"] = "i",
  ["1"] = "a",
  ["2"] = "æ",
  ["5"] = "ə",
  ["6"] = "ɐ",
  ["A"] = "u",
  ["B"] = "ɔ",
  ["C"] = "ɑ",
  ["D"] = "ɒ",
  ["F"] = "ie",
  ["G"] = "iwe",
  ["H"] = "iə",
  ["K"] = "ĭe",
  ["L"] = "ĭĕ",
  ["M"] = "ĭɛ",
  ["N"] = "ĭa",
  ["O"] = "ĭæ",
  ["P"] = "ĭə",
  ["Q"] = "ĭɐ",
  ["U"] = "ĭu",
  ["V"] = "ĭo",
  ["W"] = "ĭɑ",
  ["X"] = "ĭɒ",
  ["Z"] = "uə",
  ["a"] = "uo",
  ["b"] = "uɑ",
  ["c"] = "uɒ",
  ["e"] = "wi",
  ["f"] = "wɐ",
  ["g"] = "wa",
  ["h"] = "wæ",
  ["j"] = "ĭwe",
  ["k"] = "ĭwĕ",
  ["l"] = "ĭwɛ",
  ["m"] = "ĭwa",
  ["o"] = "ĭwu",
  ["p"] = "ĭwə",
  ["q"] = "ĭwo",
  ["r"] = "ĭwɐ",
  ["t"] = "ĭuĕ",
  ["u"] = "ĭuə",
  ["v"] = "ĭuɑ",
}

local m3 = {
  ["1"] = "平",
  ["2"] = "上",
  ["3"] = "去",
  ["6"] = "i̯平",
  ["7"] = "i̯上",
  ["8"] = "i̯去",
  ["B"] = "u̯平",
  ["C"] = "u̯上",
  ["D"] = "u̯去",
  ["G"] = "m平",
  ["H"] = "m上",
  ["I"] = "m去",
  ["J"] = "p̚入",
  ["L"] = "n平",
  ["M"] = "n上",
  ["N"] = "n去",
  ["O"] = "t̚入",
  ["Q"] = "ŋ平",
  ["R"] = "ŋ上",
  ["S"] = "ŋ去",
  ["T"] = "k̚入",
}

local function filter(input, env)
  for cand in input:iter() do
    local code = (cand.preedit or ""):gsub("%s+", "")
    if #code > 0 then
      local out = {}
      local i = 1
      while i <= #code do
        local n = math.min(3, #code - i + 1)
        local piece = ""
        for j = 1, n do
          local symbol = code:sub(i + j - 1, i + j - 1)
          local mapping = m1
          if j == 2 then
            mapping = m2
          elseif j == 3 then
            mapping = m3
          end
          piece = piece .. (mapping[symbol] or symbol)
        end
        out[#out + 1] = piece
        i = i + n
      end
      cand.preedit = table.concat(out, " ")
    end
    yield(cand)
  end
end

return filter
