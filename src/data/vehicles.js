export const vehicles = [
  {
    vehicleId: '1',
    vehicleName: 'Honda SP125',
    brand: 'Honda',
    model: 'SP125',
    category: 'BIKE',
    fuelType: 'PETROL',
    registrationNumber: 'DEMO-BIKE-001',
    description: 'A sample commuter bike listing for city rides and weekend plans.',
    specifications: [
      { name: 'Sample range', value: '180 km' },
      { name: 'Sample mileage', value: '55 km/L' },
      { name: 'Sample fuel capacity', value: '11 L' },
      { name: 'Sample luggage allowance', value: '1 small bag' }
    ],
    pricePerHour: 40,
    dailyRentalCap: 799,
    depositAmount: 2000,
    locationBranch: 'Bengaluru',
    availabilityStatus: 'AVAILABLE',
    images: [{
      url: 'https://images.unsplash.com/photo-1558981806-ec527fa84c39?auto=format&fit=crop&w=900&q=85',
      altText: 'Sample image of a petrol motorcycle'
    }]
  },
  {
    vehicleId: '2',
    vehicleName: 'Honda Activa 110',
    brand: 'Honda',
    model: 'Activa 110',
    category: 'SCOOTER',
    fuelType: 'PETROL',
    registrationNumber: 'DEMO-SCOOTER-002',
    description: 'A sample scooter listing with an easy-to-ride setup for everyday trips.',
    specifications: [
      { name: 'Sample range', value: '160 km' },
      { name: 'Sample mileage', value: '50 km/L' },
      { name: 'Sample fuel capacity', value: '5 L' },
      { name: 'Sample luggage allowance', value: '1 helmet compartment' }
    ],
    pricePerHour: 30,
    dailyRentalCap: 599,
    depositAmount: 2000,
    locationBranch: 'Mysuru',
    availabilityStatus: 'AVAILABLE',
    images: [{
      url: 'https://images.unsplash.com/photo-1586868224911-ee2d89558c54?auto=format&fit=crop&w=900&q=85',
      altText: 'Sample image of a petrol scooter'
    }]
  },
  {
    vehicleId: '3',
    vehicleName: 'TVS iQube 2.3 kWh',
    brand: 'TVS',
    model: 'iQube 2.3 kWh',
    category: 'SCOOTER',
    fuelType: 'ELECTRIC',
    registrationNumber: 'DEMO-SCOOTER-003',
    description: 'A sample electric scooter listing for quieter, short-distance travel.',
    specifications: [
      { name: 'Sample range', value: '95 km per charge' },
      { name: 'Sample charge time', value: '4 hours' },
      { name: 'Sample luggage allowance', value: '1 small bag' }
    ],
    pricePerHour: 45,
    dailyRentalCap: 899,
    depositAmount: 2000,
    locationBranch: 'Vijayapura',
    availabilityStatus: 'AVAILABLE',
    images: [{
      url: 'https://www.tvsmotor.com/electric-scooters/tvs-iqube/-/media/Vehicles/Feature/Iqube/Variant/TVS-iQube-O9/Color_Images/Pearl-White/pearl_white01.webp',
      altText: 'Sample image of an electric scooter'
    }]
  },
  {
    vehicleId: '4',
    vehicleName: 'Revolt RV400',
    brand: 'Revolt',
    model: 'RV400',
    category: 'BIKE',
    fuelType: 'ELECTRIC',
    registrationNumber: 'DEMO-BIKE-004',
    description: 'A sample electric motorcycle listing for longer city and highway rides.',
    specifications: [
      { name: 'Sample range', value: '120 km per charge' },
      { name: 'Sample charge time', value: '5 hours' },
      { name: 'Sample luggage allowance', value: '1 small bag' }
    ],
    pricePerHour: 60,
    dailyRentalCap: 1199,
    depositAmount: 2000,
    locationBranch: 'Hubballi',
    availabilityStatus: 'RENTED',
    images: [{
      url: 'https://www.revoltmotors.com/images/model/rv400/design/design-card.png',
      altText: 'Sample image of an electric motorcycle'
    }]
  }
];
